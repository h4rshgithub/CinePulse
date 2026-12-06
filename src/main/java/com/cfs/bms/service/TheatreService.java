package com.cfs.bms.service;


import com.cfs.bms.dto.MovieDto;
import com.cfs.bms.dto.TheatreDto;
import com.cfs.bms.exception.ResourceNotFoundException;
import com.cfs.bms.model.Movie;
import com.cfs.bms.model.Theatre;
import com.cfs.bms.repository.TheatreRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service

public class TheatreService {

    @Autowired
    private TheatreRepo theatreRepo;

    public TheatreDto createTheatre(TheatreDto theatreDto){
        Theatre theatre = mapToEntity(theatreDto);
        Theatre savedTheatre = theatreRepo.save(theatre);
        return mapToDto(savedTheatre);



    }

    public TheatreDto getTheatreById(Long id){
        Theatre theatre = theatreRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Theatre Not found with id "+ id ));
        return mapToDto(theatre);
    }

    public List<TheatreDto> getAllTheatre(){
        List<Theatre> theatres = theatreRepo.findAll();
        return theatres.stream()
                .map(this::mapToDto)

                .collect(Collectors.toList());
    }
    public List<TheatreDto> getTheatreByCity(String city ){
        List<Theatre> theatres = theatreRepo.findByCity(city);
        return theatres.stream()
                .map(this::mapToDto)

                .collect(Collectors.toList());
    }

    public void deleteTheatre(Long id){
        Theatre theatre = theatreRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("theatre  Not Found with id " + id ));
        theatreRepo.delete(theatre);

    }

    public TheatreDto updateTheatre(Long id , TheatreDto theatreDto){
        Theatre theatre = theatreRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Theatre Not Found"));
        theatreDto.setId(theatre.getId());
        theatreDto.setTotalScreen(theatre.getTotalScreens());
        theatreDto.setName(theatre.getName());
        theatreDto.setAddress(theatre.getAddress());
        theatreDto.setCity(theatre.getCity());


        Theatre updatedTheatre =  theatreRepo.save(theatre);

        return mapToDto(updatedTheatre);
    }



    private TheatreDto mapToDto(Theatre theatre){
        TheatreDto theatreDto = new TheatreDto();

        theatreDto.setId(theatre.getId());
        theatreDto.setCity(theatre.getCity());

        theatreDto.setAddress(theatre.getAddress());

        theatreDto.setName(theatre.getName());
        theatreDto.setTotalScreen(theatre.getTotalScreens());

        return theatreDto;



    }

    private Theatre mapToEntity(TheatreDto theatreDto){
        Theatre theatre = new Theatre();
        theatre.setAddress(theatreDto.getAddress());
        theatre.setCity(theatreDto.getCity());
        theatre.setId(theatreDto.getId());
        theatre.setTotalScreens(theatreDto.getTotalScreen());

        return theatre;

    }
}
