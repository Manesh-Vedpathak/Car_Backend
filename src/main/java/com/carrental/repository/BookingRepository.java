package com.carrental.repository;

import com.carrental.model.*;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface BookingRepository
        extends JpaRepository<Booking, Long> {

    // =====================================
    // CUSTOMER BOOKINGS
    // =====================================

    List<Booking> findByUserIdOrderByCreatedAtDesc(Long userId);


    // =====================================
    // ALL BOOKINGS
    // =====================================

    List<Booking> findAllByOrderByCreatedAtDesc();


    // =====================================
    // CHECK WHETHER CAR HAS BOOKINGS
    // =====================================

    boolean existsByCarId(Long carId);


    // =====================================
    // DATE FILTER
    // =====================================

    List<Booking>
    findByCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtDesc(
            LocalDateTime start,
            LocalDateTime end
    );


    // =====================================
    // CHECK BOOKING OVERLAP
    // =====================================

    @Query("""
        SELECT COUNT(b)
        FROM Booking b
        WHERE b.car.id = :carId
        AND b.status IN (
            com.carrental.model.BookingStatus.PENDING,
            com.carrental.model.BookingStatus.APPROVED
        )
        AND b.fromDate < :toDate
        AND b.toDate > :fromDate
    """)
    long countOverlapping(
            @Param("carId") Long carId,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate
    );


    // =====================================
    // DISTINCT CARS RESERVED TODAY
    // =====================================

    @Query("""
        SELECT COUNT(DISTINCT b.car.id)
        FROM Booking b
        WHERE b.car.active = true
        AND b.status IN (
            com.carrental.model.BookingStatus.PENDING,
            com.carrental.model.BookingStatus.APPROVED
        )
        AND b.fromDate <= :today
        AND b.toDate > :today
    """)
    long countCarsReservedOnDate(
            @Param("today") LocalDate today
    );


    // =====================================
    // TODAY'S BOOKINGS
    // =====================================

    @Query("""
        SELECT COUNT(b)
        FROM Booking b
        WHERE b.createdAt >= :start
        AND b.createdAt < :end
    """)
    long countCreatedBetween(
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end
    );


    // =====================================
    // APPROVED / REJECTED TODAY
    // =====================================

    @Query("""
        SELECT COUNT(b)
        FROM Booking b
        WHERE b.status = :status
        AND b.statusUpdatedAt >= :start
        AND b.statusUpdatedAt < :end
    """)
    long countStatusUpdatedBetween(
            @Param("status") BookingStatus status,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end
    );


    // =====================================
    // ACTUAL REVENUE RECEIVED
    // =====================================

    @Query("""
        SELECT COALESCE(SUM(b.totalAmount), 0)
        FROM Booking b
        WHERE b.paymentStatus =
            com.carrental.model.PaymentStatus.PAID
        AND b.paidAt >= :start
        AND b.paidAt < :end
    """)
    BigDecimal revenueBetween(
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end
    );

}