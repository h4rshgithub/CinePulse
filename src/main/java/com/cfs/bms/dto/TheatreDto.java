package com.cfs.bms.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TheatreDto {
    private Long id;
    private String address;
    private String city ;
    private String name ;
    private Integer totalScreen;


}
