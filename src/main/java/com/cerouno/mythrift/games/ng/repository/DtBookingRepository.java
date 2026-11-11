package com.cerouno.mythrift.games.ng.repository;

import com.cerouno.mythrift.games.ng.entity.DtBooking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DtBookingRepository extends JpaRepository<DtBooking, Long> {
    List<DtBooking> findByGameIdOrderByIdAsc(Long gameId);
}
