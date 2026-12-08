package com.carrental.controller;

import com.carrental.dto.BookingRequest;
import com.carrental.model.*;
import com.carrental.repository.*;
import com.carrental.service.CurrentUserService;
import com.carrental.service.BookingReceiptService;

import jakarta.validation.Valid;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class BookingController {

    private final BookingRepository bookings;
    private final CarRepository cars;
    private final CurrentUserService current;
    private final BookingReceiptService receiptService;

    private static final ZoneId BUSINESS_ZONE =
            ZoneId.of("Asia/Kolkata");

    private static final String BOOKING_CONFLICT_MESSAGE =
            "This car is already booked for the selected dates. "
            + "Please choose another date or another car.";

    public BookingController(
            BookingRepository bookings,
            CarRepository cars,
            CurrentUserService current,
            BookingReceiptService receiptService
    ) {
        this.bookings = bookings;
        this.cars = cars;
        this.current = current;
        this.receiptService = receiptService;
    }

    // =====================================
    // CREATE BOOKING
    // =====================================

    @PostMapping("/bookings")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> create(
            @Valid @RequestBody BookingRequest r
    ) {

        LocalDate today = LocalDate.now(BUSINESS_ZONE);

        if (r.fromDate().isBefore(today)
                || !r.toDate().isAfter(r.fromDate())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please select valid pickup and return dates."
            );
        }

        Car car = cars.findById(r.carId())
                .filter(c -> Boolean.TRUE.equals(c.getActive()))
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Car not found or currently unavailable."
                        )
                );

        long overlapping = bookings.countOverlapping(
                car.getId(),
                r.fromDate(),
                r.toDate()
        );

        if (overlapping > 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    BOOKING_CONFLICT_MESSAGE
            );
        }

        long days = ChronoUnit.DAYS.between(
                r.fromDate(),
                r.toDate()
        );

        BigDecimal totalAmount = car.getPricePerDay()
                .multiply(BigDecimal.valueOf(days));

        Booking b = new Booking();

        b.setUser(current.get());
        b.setCar(car);
        b.setFromDate(r.fromDate());
        b.setToDate(r.toDate());
        b.setTotalAmount(totalAmount);
        b.setPaymentMethod(r.paymentMethod());
        b.setPaymentStatus(PaymentStatus.PENDING);

        bookings.save(b);

        return Map.of(
                "message", "Booking request created successfully.",
                "bookingId", b.getId(),
                "days", days,
                "totalAmount", b.getTotalAmount(),
                "status", b.getStatus(),
                "paymentStatus", b.getPaymentStatus()
        );
    }

    // =====================================
    // CUSTOMER BOOKINGS
    // =====================================

    @GetMapping("/bookings/my")
    public List<Booking> mine() {

        return bookings.findByUserIdOrderByCreatedAtDesc(
                current.get().getId()
        );
    }

    // =====================================
    // DOWNLOAD PDF RECEIPT
    // =====================================

    @GetMapping(
            value = "/bookings/{id}/receipt",
            produces = MediaType.APPLICATION_PDF_VALUE
    )
    public ResponseEntity<byte[]> downloadReceipt(
            @PathVariable Long id
    ) {

        byte[] pdf = receiptService.generateReceipt(
                id,
                current.get().getId()
        );

        String filename =
                "Velora-Booking-" + id + "-Receipt.pdf";

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + filename + "\""
                )
                .contentLength(pdf.length)
                .body(pdf);
    }

    // =====================================
    // ADMIN BOOKINGS - DEFAULT TODAY
    // =====================================

    @GetMapping("/admin/bookings")
    public List<Booking> all(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date
    ) {

        LocalDate selectedDate = date != null
                ? date
                : LocalDate.now(BUSINESS_ZONE);

        LocalDateTime start =
                selectedDate.atStartOfDay();

        LocalDateTime end =
                selectedDate.plusDays(1).atStartOfDay();

        return bookings
                .findByCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtDesc(
                        start,
                        end
                );
    }

    // =====================================
    // ADMIN APPROVE / REJECT
    // =====================================

    @PatchMapping("/admin/bookings/{id}/status")
    public Map<String, Object> status(
            @PathVariable Long id,
            @RequestParam BookingStatus value
    ) {

        Booking b = bookings.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Booking not found."
                        )
                );

        if (value != BookingStatus.APPROVED
                && value != BookingStatus.REJECTED) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only APPROVED or REJECTED is allowed."
            );
        }

        if (b.getStatus() != BookingStatus.PENDING) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only pending bookings can be approved or rejected."
            );
        }

        // Check availability before approval.
        if (value == BookingStatus.APPROVED) {

            long overlapping = bookings.countOverlapping(
                    b.getCar().getId(),
                    b.getFromDate(),
                    b.getToDate()
            );

            // Current pending booking is included.
            if (overlapping > 1) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "This car already has another booking "
                        + "for the selected dates."
                );
            }
        }

        b.setStatus(value);

        b.setStatusUpdatedAt(
                LocalDateTime.now(BUSINESS_ZONE)
        );

        bookings.save(b);

        return Map.of(
                "message", "Booking updated successfully.",
                "status", b.getStatus(),
                "statusUpdatedAt", b.getStatusUpdatedAt()
        );
    }

    // =====================================
    // ADMIN CONFIRM PAYMENT
    // =====================================

    @PatchMapping("/admin/bookings/{id}/payment")
    public Map<String, Object> adminPayment(
            @PathVariable Long id,
            @RequestParam PaymentStatus value
    ) {

        Booking b = bookings.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Booking not found."
                        )
                );

        if (value != PaymentStatus.PAID
                && value != PaymentStatus.FAILED) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only PAID or FAILED is allowed."
            );
        }

        // Do not accept payment for rejected or cancelled bookings.
        if (b.getStatus() == BookingStatus.REJECTED
                || b.getStatus() == BookingStatus.CANCELLED) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Payment cannot be updated for a rejected "
                    + "or cancelled booking."
            );
        }

        if (b.getPaymentStatus() == PaymentStatus.PAID) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This booking is already marked as PAID."
            );
        }

        if (value == PaymentStatus.PAID) {

            // Admin must verify actual receipt of money first.
            b.setPaidAt(
                    LocalDateTime.now(BUSINESS_ZONE)
            );

        } else {

            b.setPaidAt(null);
        }

        b.setPaymentStatus(value);

        bookings.save(b);

        return Map.of(
                "message", "Payment status updated successfully.",
                "paymentStatus", b.getPaymentStatus(),
                "paidAt", b.getPaidAt() == null
                        ? ""
                        : b.getPaidAt().toString()
        );
    }

    // =====================================
    // CUSTOMER PAYMENT STATUS
    // =====================================

    // Customers cannot manually mark payments as PAID.
    // Use a verified payment gateway callback for online payments.

    @PatchMapping("/bookings/{id}/payment")
    public Map<String, Object> payment(
            @PathVariable Long id,
            @RequestParam PaymentStatus value
    ) {

        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Payment status can only be updated after verified payment."
        );
    }
}