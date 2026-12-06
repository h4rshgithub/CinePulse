package com.cfs.bms.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "bookings")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Booking {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id ;


    @Column(name = "booking_no", nullable = false)
    private String bookingNumber;

    @Column(nullable = false)
    private LocalDateTime bookingtime;

    @ManyToOne
    @JoinColumn(name = "user_id" , nullable = false)
    private User user;

    @ManyToOne
    @JoinColumn(name = "show_id" , nullable = false)
    private Show show;

    @Column(nullable = false)
    private String status; // confimed . cancelled , pending

    @Column(nullable = false)
    private Double totalAmt ;

    @OneToMany(mappedBy = "booking" , cascade = CascadeType.ALL)
    private List<ShowSeat> showSeat;


    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "payment_id")
    private Payment payment;




}


