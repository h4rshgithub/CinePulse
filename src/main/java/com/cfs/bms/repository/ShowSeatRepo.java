package com.cfs.bms.repository;

import com.cfs.bms.model.ShowSeat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ShowSeatRepo extends JpaRepository<ShowSeat, Long> {

    List<ShowSeat> findByShowId(Long showId);

    // Standard derived method
    List<ShowSeat> findByShowIdAndStatus(Long showId, String status);

    // Explicit alias so ShowService's findByStatus(showId, status) compiles directly
    @Query("SELECT ss FROM ShowSeat ss WHERE ss.show.id = :showId AND ss.status = :status")
    List<ShowSeat> findByStatus(@Param("showId") Long showId, @Param("status") String status);

    // Used by BookingService to prevent double booking
    @Query("SELECT ss FROM ShowSeat ss WHERE ss.show.id = :showId AND ss.seat.id IN :seatIds")
    List<ShowSeat> findByShowIdAndSeatIdIn(@Param("showId") Long showId, @Param("seatIds") List<Long> seatIds);
}