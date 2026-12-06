package com.cfs.bms.service;

import com.cfs.bms.config.RazorpayConfig;
import com.cfs.bms.dto.*;
import com.cfs.bms.exception.ResourceNotFoundException;
import com.cfs.bms.exception.SeatUnavalaibleException;
import com.cfs.bms.model.*;
import com.cfs.bms.repository.BookingRepo;
import com.cfs.bms.repository.ShowRepo;
import com.cfs.bms.repository.ShowSeatRepo;
import com.cfs.bms.repository.UserRepo;
import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.Utils;
import jakarta.transaction.Transactional;
import org.json.JSONObject; // Correct Razorpay JSON import
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class BookingService {

    @Autowired
    private UserRepo userRepo;

    @Autowired
    private ShowRepo showRepo;

    @Autowired
    private ShowSeatRepo showSeatRepo;

    @Autowired
    private BookingRepo bookingRepo;

    @Autowired
    private RazorpayClient razorpayClient;

    @Autowired
    private RazorpayConfig razorpayConfig;

    @Transactional
    public BookingDto createBooking(BookingRequestDto bookingRequest, String userEmail) {
        // 1. Fetch user by email from the verified token
        User user = userRepo.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));

        // 2. Fetch the show
        Show show = showRepo.findById(bookingRequest.getShowId())
                .orElseThrow(() -> new ResourceNotFoundException("Show Not Found"));

        // 3. Fetch exact show seats
        List<ShowSeat> selectedSeats = showSeatRepo.findByShowIdAndSeatIdIn(
                bookingRequest.getShowId(),
                bookingRequest.getSeatIds()
        );

        if (selectedSeats.size() != bookingRequest.getSeatIds().size()) {
            throw new SeatUnavalaibleException("One or more selected seats were not found for this show.");
        }

        // 4. Strict check for availability
        for (ShowSeat seat : selectedSeats) {
            if (!"AVAILABLE".equalsIgnoreCase(seat.getStatus())) {
                throw new SeatUnavalaibleException("Seat " + seat.getSeat().getSeatNo() + " is already booked or unavailable!");
            }
        }

        // 5. Calculate total
        Double totalAmount = selectedSeats.stream()
                .mapToDouble(ShowSeat::getPrice)
                .sum();

        // 6. Payment record
        Payment payment = new Payment();
        payment.setAmount(totalAmount);
        payment.setPaymentTime(LocalDateTime.now());
        payment.setPaymentMethod(bookingRequest.getPaymentMethod());
        payment.setStatus("SUCCESS");
        payment.setTranscationId(UUID.randomUUID().toString());

        // 7. Booking record linked to verified user
        Booking booking = new Booking();
        booking.setUser(user);
        booking.setShow(show);
        booking.setBookingtime(LocalDateTime.now());
        booking.setStatus("CONFIRMED");
        booking.setTotalAmt(totalAmount);
        booking.setBookingNumber(UUID.randomUUID().toString());
        booking.setPayment(payment);

        Booking savedBooking = bookingRepo.save(booking);

        for (ShowSeat seat : selectedSeats) {
            seat.setStatus("BOOKED");
            seat.setBooking(savedBooking);
        }
        showSeatRepo.saveAll(selectedSeats);

        return mapToBookingDto(savedBooking, selectedSeats);
    }

    public BookingDto getBookingById(Long id) {
        Booking booking = bookingRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + id));
        List<ShowSeat> seats = showSeatRepo.findAll()
                .stream()
                .filter(seat -> seat.getBooking() != null && seat.getBooking().getId().equals(booking.getId()))
                .collect(Collectors.toList());
        return mapToBookingDto(booking, seats);
    }

    public BookingDto getBookingByNumber(String bookingNumber) {
        Booking booking = bookingRepo.findByBookingNumber(bookingNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with booking number: " + bookingNumber));
        List<ShowSeat> seats = showSeatRepo.findAll()
                .stream()
                .filter(seat -> seat.getBooking() != null && seat.getBooking().getId().equals(booking.getId()))
                .collect(Collectors.toList());
        return mapToBookingDto(booking, seats);
    }

    public List<BookingDto> getBookingByUserId(Long userId) {
        List<Booking> bookings = bookingRepo.findByUserId(userId);

        return bookings.stream()
                .map(booking -> {
                    List<ShowSeat> seats = showSeatRepo.findAll()
                            .stream()
                            .filter(seat -> seat.getBooking() != null && seat.getBooking().getId().equals(booking.getId()))
                            .collect(Collectors.toList());
                    return mapToBookingDto(booking, seats);
                }).collect(Collectors.toList());
    }

    @Transactional
    public BookingDto cancelBooking(Long id) {
        Booking booking = bookingRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
        booking.setStatus("CANCELLED");

        List<ShowSeat> seats = showSeatRepo.findAll()
                .stream()
                .filter(seat -> seat.getBooking() != null && seat.getBooking().getId().equals(booking.getId()))
                .toList();

        seats.forEach(seat -> {
            seat.setStatus("AVAILABLE");
            seat.setBooking(null);
        });
        if (booking.getPayment() != null) {
            booking.getPayment().setStatus("REFUNDED");
        }

        Booking updateBooking = bookingRepo.save(booking);
        showSeatRepo.saveAll(seats);

        return mapToBookingDto(updateBooking, seats);
    }

    // 1. Initiate Booking & Create Razorpay Order
    @Transactional
    public RazorpayOrderResponseDto initiateBooking(InitiateBookingRequestDto request, String userEmail) throws Exception {
        User user = userRepo.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Show show = showRepo.findById(request.getShowId())
                .orElseThrow(() -> new ResourceNotFoundException("Show not found"));

        List<ShowSeat> selectedSeats = showSeatRepo.findByShowIdAndSeatIdIn(request.getShowId(), request.getSeatIds());
        if (selectedSeats.size() != request.getSeatIds().size()) {
            throw new SeatUnavalaibleException("Some selected seats do not exist.");
        }

        for (ShowSeat seat : selectedSeats) {
            if (!"AVAILABLE".equalsIgnoreCase(seat.getStatus())) {
                throw new SeatUnavalaibleException("Seat " + seat.getSeat().getSeatNo() + " is no longer available.");
            }
            seat.setStatus("LOCKED");
        }
        showSeatRepo.saveAll(selectedSeats);

        Double totalAmount = selectedSeats.stream().mapToDouble(ShowSeat::getPrice).sum();

        // Create Order on Razorpay (Amount in Paise: 1 INR = 100 Paise)
        JSONObject orderRequest = new JSONObject();
        orderRequest.put("amount", (int) (totalAmount * 100));
        orderRequest.put("currency", "INR");
        orderRequest.put("receipt", "txn_" + System.currentTimeMillis());

        Order razorpayOrder = razorpayClient.orders.create(orderRequest);
        String rzpOrderId = razorpayOrder.get("id");

        // Save Pending Booking & Payment in DB
        Payment payment = new Payment();
        payment.setAmount(totalAmount);
        payment.setPaymentMethod("RAZORPAY");
        payment.setStatus("PENDING");
        payment.setTranscationId(rzpOrderId);
        payment.setPaymentTime(LocalDateTime.now());

        Booking booking = new Booking();
        booking.setUser(user);
        booking.setShow(show);
        booking.setBookingtime(LocalDateTime.now());
        booking.setStatus("PENDING");
        booking.setTotalAmt(totalAmount);
        booking.setBookingNumber("BKG-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        booking.setPayment(payment);

        Booking savedBooking = bookingRepo.save(booking);

        for (ShowSeat seat : selectedSeats) {
            seat.setBooking(savedBooking);
        }
        showSeatRepo.saveAll(selectedSeats);

        return new RazorpayOrderResponseDto(
                rzpOrderId,
                "INR",
                totalAmount,
                razorpayConfig.getKeyId(),
                savedBooking.getId()
        );
    }

    // 2. Verify Razorpay Payment Signature
    @Transactional
    public BookingDto verifyAndConfirmBooking(PaymentVerificationDto dto) throws Exception {
        Booking booking = bookingRepo.findById(dto.getBookingId())
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));

        JSONObject options = new JSONObject();
        options.put("razorpay_order_id", dto.getRazorpayOrderId());
        options.put("razorpay_payment_id", dto.getRazorpayPaymentId());
        options.put("razorpay_signature", dto.getRazorpaySignature());

        boolean isSignatureValid = Utils.verifyPaymentSignature(options, razorpayConfig.getKeySecret());

        if (!isSignatureValid) {
            throw new RuntimeException("Payment signature verification failed. Possible tampering detected.");
        }

        // Mark payment & booking as confirmed
        booking.setStatus("CONFIRMED");
        if (booking.getPayment() != null) {
            booking.getPayment().setStatus("SUCCESS");
            booking.getPayment().setTranscationId(dto.getRazorpayPaymentId());
            booking.getPayment().setPaymentTime(LocalDateTime.now());
        }

        List<ShowSeat> seats = showSeatRepo.findAll().stream()
                .filter(s -> s.getBooking() != null && s.getBooking().getId().equals(booking.getId()))
                .toList();

        seats.forEach(s -> s.setStatus("BOOKED"));
        showSeatRepo.saveAll(seats);

        Booking confirmedBooking = bookingRepo.save(booking);
        return mapToBookingDto(confirmedBooking, seats);
    }

    public BookingDto mapToBookingDto(Booking booking, List<ShowSeat> seats) {
        BookingDto bookingDto = new BookingDto();
        bookingDto.setId(booking.getId());
        bookingDto.setBookingNumber(booking.getBookingNumber());
        bookingDto.setBookingTime(LocalDate.from(booking.getBookingtime()));
        bookingDto.setStatus(booking.getStatus());
        bookingDto.setAmount(booking.getTotalAmt());

        UserDto userDto = new UserDto();
        userDto.setId(booking.getUser().getId());
        userDto.setEmail(booking.getUser().getEmail());
        userDto.setName(booking.getUser().getName());
        userDto.setPhoneNumber(booking.getUser().getPhoneNumber());

        bookingDto.setUser(userDto);

        ShowDto showDto = new ShowDto();
        showDto.setId(booking.getShow().getId());
        showDto.setStartTime(booking.getShow().getStartTime());
        showDto.setEndTime(booking.getShow().getEndTime());

        MovieDto movieDto = new MovieDto();
        movieDto.setDescription(booking.getShow().getMovie().getDescription());
        movieDto.setId(booking.getShow().getMovie().getId());
        movieDto.setDuration(booking.getShow().getMovie().getDurationMins());
        movieDto.setGenere(booking.getShow().getMovie().getGenre());
        movieDto.setLanguage(booking.getShow().getMovie().getLanguage());
        movieDto.setPosterUrl(booking.getShow().getMovie().getPosterUrl());
        movieDto.setReleaseDate(booking.getShow().getMovie().getReleaseDate());
        movieDto.setTitle(booking.getShow().getMovie().getTitle());

        showDto.setMovie(movieDto);

        ScreenDto screenDto = new ScreenDto();
        screenDto.setId(booking.getShow().getScreen().getId());
        screenDto.setName(booking.getShow().getScreen().getName());
        screenDto.setTotalSeats(booking.getShow().getScreen().getTotalSeats());

        TheatreDto theatreDto = new TheatreDto();
        theatreDto.setId(booking.getShow().getScreen().getTheatre().getId());
        theatreDto.setName(booking.getShow().getScreen().getTheatre().getName());
        theatreDto.setAddress(booking.getShow().getScreen().getTheatre().getAddress());
        theatreDto.setCity(booking.getShow().getScreen().getTheatre().getCity());
        theatreDto.setTotalScreen(booking.getShow().getScreen().getTheatre().getTotalScreens());

        screenDto.setTheatre(theatreDto);

        showDto.setScreen(screenDto);
        bookingDto.setShow(showDto);

        List<ShowSeatDto> seatDt = seats.stream()
                .map(seat -> {
                    ShowSeatDto seatDto = new ShowSeatDto();
                    seatDto.setId(seat.getId());
                    seatDto.setPrice(seat.getPrice());
                    seatDto.setStatus(seat.getStatus());

                    SeatDto baseSeatDto = new SeatDto();
                    baseSeatDto.setId(seat.getSeat().getId());
                    baseSeatDto.setSeatNumber(seat.getSeat().getSeatNo());
                    baseSeatDto.setSeatType(seat.getSeat().getSeatType());
                    baseSeatDto.setBasePrice(seat.getSeat().getBasePrice());

                    seatDto.setSeat(baseSeatDto);
                    return seatDto;
                }).collect(Collectors.toList());

        bookingDto.setSeats(seatDt);
        if (booking.getPayment() != null) {
            PaymentDto paymentDto = new PaymentDto();
            paymentDto.setId(booking.getPayment().getId());
            paymentDto.setAmount(booking.getPayment().getAmount());
            paymentDto.setPaymentMethod(booking.getPayment().getPaymentMethod());
            paymentDto.setPaymentTime(booking.getPayment().getPaymentTime());
            paymentDto.setTranscationId(booking.getPayment().getTranscationId());
            paymentDto.setStatus(booking.getPayment().getStatus());

            bookingDto.setPayment(paymentDto);
        }

        return bookingDto;
    }
}