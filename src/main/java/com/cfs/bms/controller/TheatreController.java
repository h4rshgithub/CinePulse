package com.cfs.bms.controller;

import com.cfs.bms.dto.TheatreDto;
import com.cfs.bms.service.TheatreService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/theatres")
public class TheatreController {

    @Autowired
    private TheatreService theatreService;

    @PostMapping
    public ResponseEntity<TheatreDto> createTheatre(@RequestBody TheatreDto theatreDto) {
        return new ResponseEntity<>(theatreService.createTheatre(theatreDto), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    public ResponseEntity<TheatreDto> getTheatreById(@PathVariable Long id) {
        return ResponseEntity.ok(theatreService.getTheatreById(id));
    }

    @GetMapping
    public ResponseEntity<List<TheatreDto>> getAllTheatres(@RequestParam(required = false) String city) {
        if (city != null && !city.isBlank()) {
            return ResponseEntity.ok(theatreService.getTheatreByCity(city));
        }
        return ResponseEntity.ok(theatreService.getAllTheatre());
    }

    @GetMapping("/city/{city}")
    public ResponseEntity<List<TheatreDto>> getTheatresByCity(@PathVariable String city) {
        return ResponseEntity.ok(theatreService.getTheatreByCity(city));
    }

    @PutMapping("/{id}")
    public ResponseEntity<TheatreDto> updateTheatre(@PathVariable Long id, @RequestBody TheatreDto theatreDto) {
        return ResponseEntity.ok(theatreService.updateTheatre(id, theatreDto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteTheatre(@PathVariable Long id) {
        theatreService.deleteTheatre(id);
        return ResponseEntity.ok("Theatre deleted successfully with id: " + id);
    }
}