package com.cfs.bms.service;

import com.cfs.bms.dto.*;
import com.cfs.bms.exception.ResourceNotFoundException;
import com.cfs.bms.model.Movie;
import com.cfs.bms.model.Screen;
import com.cfs.bms.model.Show;
import com.cfs.bms.model.ShowSeat;
import com.cfs.bms.repository.MovieRepo;
import com.cfs.bms.repository.ScreenRepo;
import com.cfs.bms.repository.ShowRepo;
import com.cfs.bms.repository.ShowSeatRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ShowService {

    @Autowired
    private MovieRepo movieRepo;

    @Autowired
    private ScreenRepo screenRepo;

    @Autowired
    private ShowRepo showRepo;

    @Autowired
    private ShowSeatRepo showSeatRepo;

    public ShowDto createShow(ShowDto showDto) {
        Show show = new Show();
        Movie movie = movieRepo.findById(showDto.getMovie().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Movie not found"));
        Screen screen = screenRepo.findById(showDto.getScreen().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Screen not found"));
        show.setMovie(movie);
        show.setScreen(screen);
        show.setStartTime(showDto.getStartTime());
        show.setEndTime(showDto.getEndTime());

        Show savedShow = showRepo.save(show);

        List<ShowSeat> availableSeats = showSeatRepo.findByStatus(savedShow.getId(), "AVAILABLE");
        return mapToDto(savedShow, availableSeats);
    }

    public ShowDto getShowById(Long id) {
        Show show = showRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Show not found with id " + id));
        List<ShowSeat> availableSeats = showSeatRepo.findByStatus(show.getId(), "AVAILABLE");
        return mapToDto(show, availableSeats);
    }

    public List<ShowDto> getAllShows() {
        List<Show> shows = showRepo.findAll();
        return shows.stream()
                .map(show -> {
                    List<ShowSeat> availableSeats = showSeatRepo.findByStatus(show.getId(), "AVAILABLE");
                    return mapToDto(show, availableSeats);
                }).collect(Collectors.toList());
    }

    public List<ShowDto> getShowsByMovie(Long movieId) {
        List<Show> shows = showRepo.findByMovieId(movieId);
        return shows.stream()
                .map(show -> {
                    List<ShowSeat> availableSeats = showSeatRepo.findByStatus(show.getId(), "AVAILABLE");
                    return mapToDto(show, availableSeats);
                }).collect(Collectors.toList());
    }

    public List<ShowDto> getShowsByMovieAndCity(Long movieId, String city) {
        List<Show> shows = showRepo.findByMovie_IdAndScreen_Theatre_City(movieId, city);
        return shows.stream()
                .map(show -> {
                    List<ShowSeat> availableSeats = showSeatRepo.findByStatus(show.getId(), "AVAILABLE");
                    return mapToDto(show, availableSeats);
                }).collect(Collectors.toList());
    }

    public List<ShowDto> getShowsByDaterange(LocalDateTime startDate, LocalDateTime endDate) {
        List<Show> shows = showRepo.findByStartTimeBetween(startDate, endDate);
        return shows.stream()
                .map(show -> {
                    List<ShowSeat> availableSeats = showSeatRepo.findByStatus(show.getId(), "AVAILABLE");
                    return mapToDto(show, availableSeats);
                }).collect(Collectors.toList());
    }

    private ShowDto mapToDto(Show show, List<ShowSeat> availableSeat) {
        ShowDto showDto = new ShowDto();
        showDto.setId(show.getId());
        showDto.setStartTime(show.getStartTime());
        showDto.setEndTime(show.getEndTime());
        showDto.setMovie(new MovieDto(
                show.getMovie().getId(),
                show.getMovie().getTitle(),
                show.getMovie().getDescription(),
                show.getMovie().getLanguage(),
                show.getMovie().getGenre(),
                show.getMovie().getReleaseDate(),
                show.getMovie().getPosterUrl(),
                show.getMovie().getDurationMins()
        ));

        TheatreDto theatreDto = new TheatreDto(
                show.getScreen().getTheatre().getId(),
                show.getScreen().getTheatre().getAddress(),
                show.getScreen().getTheatre().getCity(),
                show.getScreen().getTheatre().getName(),
                show.getScreen().getTheatre().getTotalScreens()
        );

        showDto.setScreen(new ScreenDto(
                show.getScreen().getId(),
                show.getScreen().getName(),
                show.getScreen().getTotalSeats(),
                theatreDto
        ));

        List<ShowSeatDto> seatDtos = availableSeat.stream()
                .map(seat -> {
                    ShowSeatDto seatDto = new ShowSeatDto();
                    seatDto.setId(seat.getId());
                    seatDto.setStatus(seat.getStatus());
                    seatDto.setPrice(seat.getPrice());

                    SeatDto baseSeatDto = new SeatDto();
                    baseSeatDto.setId(seat.getSeat().getId());
                    baseSeatDto.setSeatNumber(seat.getSeat().getSeatNo());
                    baseSeatDto.setBasePrice(seat.getSeat().getBasePrice());
                    baseSeatDto.setSeatType(seat.getSeat().getSeatType());

                    seatDto.setSeat(baseSeatDto);
                    return seatDto;
                }).collect(Collectors.toList());

        showDto.setAvailableSeats(seatDtos);
        return showDto;
    }
}