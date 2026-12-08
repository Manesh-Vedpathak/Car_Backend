package com.carrental.service;

import com.carrental.model.BookingStatus;
import com.carrental.repository.BookingRepository;
import com.carrental.repository.CarRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Service
public class AdminReportService {

    private final BookingRepository bookings;
    private final CarRepository cars;

    private static final ZoneId INDIA_ZONE =
            ZoneId.of("Asia/Kolkata");

    public AdminReportService(
            BookingRepository bookings,
            CarRepository cars
    ) {
        this.bookings = bookings;
        this.cars = cars;
    }

    public record DailyReport(
            LocalDate reportDate,
            long totalCars,
            long todayBookings,
            long approvedToday,
            long rejectedToday,
            long availableToday,
            BigDecimal todayRevenue
    ) {}

    @Transactional(readOnly = true)
    public DailyReport generateDailyReport(LocalDate date) {

        if (date == null) {
            throw new IllegalArgumentException(
                    "Report date is required."
            );
        }

        LocalDateTime start =
                date.atStartOfDay();

        LocalDateTime end =
                date.plusDays(1).atStartOfDay();

        // Total cars, including inactive cars.
        long totalCars = cars.count();

        // Only active cars can be available for rental.
        long activeCars = cars.countByActiveTrue();

        // Bookings created on selected date.
        long todayBookings =
                bookings.countCreatedBetween(start, end);

        // Bookings approved on selected date.
        long approvedToday =
                bookings.countStatusUpdatedBetween(
                        BookingStatus.APPROVED,
                        start,
                        end
                );

        // Bookings rejected on selected date.
        long rejectedToday =
                bookings.countStatusUpdatedBetween(
                        BookingStatus.REJECTED,
                        start,
                        end
                );

        // Distinct active cars reserved on selected date.
        long reservedCars =
                bookings.countCarsReservedOnDate(date);

        long availableToday =
                Math.max(0, activeCars - reservedCars);

        // Actual payments received on selected date.
        BigDecimal todayRevenue =
                bookings.revenueBetween(start, end);

        if (todayRevenue == null) {
            todayRevenue = BigDecimal.ZERO;
        }

        return new DailyReport(
                date,
                totalCars,
                todayBookings,
                approvedToday,
                rejectedToday,
                availableToday,
                todayRevenue
        );
    }
}