package com.cfs.bms.dto;

import com.cfs.bms.model.ShowSeat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BookingDto {

    private Long id;
    private String bookingNumber;
    private LocalDate bookingTime;

    private UserDto user;
    private ShowDto show ;
     private String status;
     private Double amount ;

     private List<ShowSeatDto> seats;

     private PaymentDto payment;




}
