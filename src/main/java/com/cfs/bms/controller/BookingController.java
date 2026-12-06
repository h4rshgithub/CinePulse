package com.cfs.bms.controller;

import com.cfs.bms.dto.*;
import com.cfs.bms.service.BookingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    @Autowired
    private BookingService bookingService;

    @PostMapping
    public ResponseEntity<BookingDto> createBooking(
            @RequestBody BookingRequestDto bookingRequest,
            Authentication authentication // <-- Injected automatically from JWT
    ) {
        String userEmail = authentication.getName();
        return new ResponseEntity<>(bookingService.createBooking(bookingRequest, userEmail), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    public ResponseEntity<BookingDto> getBookingById(@PathVariable Long id) {
        return ResponseEntity.ok(bookingService.getBookingById(id));
    }

    @PostMapping("/initiate")
    public ResponseEntity<RazorpayOrderResponseDto> initiateBooking(
            @RequestBody InitiateBookingRequestDto request,
            Authentication authentication
    ) throws Exception {
        return ResponseEntity.ok(bookingService.initiateBooking(request, authentication.getName()));
    }

    @PostMapping("/verify-payment")
    public ResponseEntity<BookingDto> verifyPayment(@RequestBody PaymentVerificationDto dto) throws Exception {
        return ResponseEntity.ok(bookingService.verifyAndConfirmBooking(dto));
    }
}