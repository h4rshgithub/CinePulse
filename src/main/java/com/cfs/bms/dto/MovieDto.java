package com.cfs.bms.dto;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MovieDto {
    private Long id;
    private String title;
    private String description;
    private String language;;
    private String genere;
    private String releaseDate;
    private String posterUrl;
    private Integer duration;
}
