package com.cerouno.ng_api.repository;

import com.cerouno.ng_api.entity.DtBooking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DtBookingRepository extends JpaRepository<DtBooking, Long> {
    List<DtBooking> findByGameIdOrderByIdAsc(Long gameId);
}
