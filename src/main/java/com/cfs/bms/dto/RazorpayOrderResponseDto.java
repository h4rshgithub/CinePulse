package com.cfs.bms.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class RazorpayOrderResponseDto {
    private String razorpayOrderId;
    private String currency;
    private Double amount;
    private String razorpayKeyId;
    private Long bookingId;
}