package com.cfs.bms.dto;

import lombok.Getter;
import lombok.Setter;
import java.util.List;

@Getter
@Setter
public class InitiateBookingRequestDto {
    private Long showId;
    private List<Long> seatIds;
}