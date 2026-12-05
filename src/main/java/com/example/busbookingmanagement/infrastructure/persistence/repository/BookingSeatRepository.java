package com.example.busbookingmanagement.infrastructure.persistence.repository;

import com.example.busbookingmanagement.domain.model.BookingSeat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BookingSeatRepository extends JpaRepository<BookingSeat, Long> {
    List<BookingSeat> findByBookingBookingId(Long bookingId);
    long countByBookingBookingId(Long bookingId);
}

