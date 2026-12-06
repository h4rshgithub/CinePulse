package com.cfs.bms.dto;


import com.cfs.bms.model.Seat;
import com.cfs.bms.model.Show;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ShowSeatDto {

    private Long id;
    private ShowDto show;
    private SeatDto seat;
    private  String status;
    private Double price ;

}
