package com.cfs.bms.repository;

import com.cfs.bms.model.Show;
import com.cfs.bms.model.Theatre;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface TheatreRepo extends JpaRepository<Theatre, Long> {


    List<Theatre> findByCity(String city);



    

}
