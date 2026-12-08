package com.carrental.controller;

import com.carrental.model.BookingStatus;
import com.carrental.repository.BookingRepository;
import com.carrental.repository.CarRepository;

import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/dashboard")
public class AdminDashboardController {

    private final CarRepository cars;
    private final BookingRepository bookings;

    private static final ZoneId BUSINESS_ZONE =
            ZoneId.of("Asia/Kolkata");

    public AdminDashboardController(
            CarRepository cars,
            BookingRepository bookings
    ) {
        this.cars = cars;
        this.bookings = bookings;
    }

    @GetMapping
    public Map<String, Object> dashboard() {

        LocalDate today =
                LocalDate.now(BUSINESS_ZONE);

        LocalDateTime start =
                today.atStartOfDay();

        LocalDateTime end =
                today.plusDays(1).atStartOfDay();

        long totalCars =
                cars.count();

        long activeCars =
                cars.countByActiveTrue();

        long todayBookings =
                bookings.countCreatedBetween(start, end);

        long approvedBookings =
                bookings.countStatusUpdatedBetween(
                        BookingStatus.APPROVED,
                        start,
                        end
                );

        long rejectedBookings =
                bookings.countStatusUpdatedBetween(
                        BookingStatus.REJECTED,
                        start,
                        end
                );

        long reservedCars =
                bookings.countCarsReservedOnDate(today);

        long availableCars =
                Math.max(0, activeCars - reservedCars);

        BigDecimal todayRevenue =
                bookings.revenueBetween(start, end);

        Map<String, Object> result =
                new LinkedHashMap<>();

        result.put("totalCars", totalCars);
        result.put("todayBookings", todayBookings);
        result.put("approvedBookings", approvedBookings);
        result.put("rejectedBookings", rejectedBookings);
        result.put("availableCars", availableCars);
        result.put("todayRevenue", todayRevenue);
        result.put("date", today.toString());

        return result;
    }
}