package com.cfs.bms.service;

import com.cfs.bms.dto.MovieDto;
import com.cfs.bms.exception.ResourceNotFoundException;
import com.cfs.bms.model.Movie;
import com.cfs.bms.repository.MovieRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class MovieService {

    @Autowired
    private MovieRepo movieRepo;

    public MovieDto createMovieDto(MovieDto movieDto){
        Movie movie= mapToEntity(movieDto);
        Movie saveMovie = movieRepo.save(movie);
        return mapToDto(saveMovie);

    }

    public MovieDto getMovieById(Long id){
        Movie movie = movieRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Movie Not Found"));
        return mapToDto(movie);
    }

    public List<MovieDto> getAllMovies(){
        List<Movie> movies = movieRepo.findAll();

        return movies.stream()

                .map(this::mapToDto)
                .collect(Collectors.toList());

    }

    public List<MovieDto> getMovieByLanguage(String language){
        List<Movie> movies = movieRepo.findByLanguage(language);


        return movies.stream()

                .map(this::mapToDto)
                .collect(Collectors.toList());

    }

    public List<MovieDto> getMovieByGenre(String genre){
        List<Movie> movies = movieRepo.findByGenre(genre);


        return movies.stream()

                .map(this::mapToDto)
                .collect(Collectors.toList());

    }


    public List<MovieDto> searchMovie(String title){
        List<Movie> movies = movieRepo.findByTitle(title);


        return movies.stream()

                .map(this::mapToDto)
                .collect(Collectors.toList());

    }

    public MovieDto updateMovie(Long id , MovieDto movieDto){
        Movie movie = movieRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Movie Not Found"));
        movieDto.setId(movie.getId());
        movieDto.setTitle(movie.getTitle());
        movieDto.setReleaseDate(movie.getReleaseDate());
        movieDto.setPosterUrl(movie.getPosterUrl());
        movieDto.setGenere(movie.getGenre());
        movieDto.setDuration(movie.getDurationMins());
        movieDto.setDescription(movie.getDescription());

        Movie updatedMovie =  movieRepo.save(movie);

        return mapToDto(updatedMovie);


    }

    public void deleteMovie(Long id){
        Movie movie = movieRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Movie Not Found"));
        movieRepo.delete(movie);


    }

    private MovieDto mapToDto(Movie movie){
        MovieDto movieDto = new MovieDto();
        movieDto.setId(movie.getId());
        movieDto.setTitle(movie.getTitle());
        movieDto.setReleaseDate(movie.getReleaseDate());
        movieDto.setPosterUrl(movie.getPosterUrl());
        movieDto.setGenere(movie.getGenre());
        movieDto.setDuration(movie.getDurationMins());
        movieDto.setDescription(movie.getDescription());

        return movieDto;

    }

    public Movie mapToEntity(MovieDto movieDto){
        Movie movie= new Movie();
        movie.setTitle(movieDto.getTitle());
        movie.setDescription(movieDto.getDescription());
        movie.setDurationMins(movieDto.getDuration());
        movie.setGenre(movieDto.getGenere());
        movie.setId(movieDto.getId());
        movie.setLanguage(movieDto.getLanguage());
        movie.setPosterUrl(movieDto.getPosterUrl());
        movie.setReleaseDate(movieDto.getReleaseDate());
        return movie;


    }

}
