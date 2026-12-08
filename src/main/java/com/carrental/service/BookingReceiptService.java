package com.carrental.service;

import com.carrental.model.Booking;
import com.carrental.repository.BookingRepository;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;

@Service
public class BookingReceiptService {

    private final BookingRepository bookings;

    private static final Color GOLD = new Color(216, 182, 108);
    private static final Color DARK = new Color(25, 29, 36);
    private static final Color MUTED = new Color(105, 114, 126);

    public BookingReceiptService(BookingRepository bookings) {
        this.bookings = bookings;
    }

    @Transactional(readOnly = true)
    public byte[] generateReceipt(Long bookingId, Long customerId) {

        Booking booking = bookings.findById(bookingId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Booking not found."
                        )
                );

        // A customer can download only their own receipt.
        if (booking.getUser() == null
                || booking.getUser().getId() == null
                || !booking.getUser().getId().equals(customerId)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot download another customer's receipt."
            );
        }

        try (
                PDDocument document = new PDDocument();
                ByteArrayOutputStream output = new ByteArrayOutputStream()
        ) {

            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);

            PDType1Font regular = new PDType1Font(
                    Standard14Fonts.FontName.HELVETICA
            );

            PDType1Font bold = new PDType1Font(
                    Standard14Fonts.FontName.HELVETICA_BOLD
            );

            try (PDPageContentStream content =
                         new PDPageContentStream(document, page)) {

                float left = 55;
                float right = 540;
                float y = 780;

                // HEADER
                content.setNonStrokingColor(DARK);
                content.addRect(0, 690, 595, 152);
                content.fill();

                drawText(content, bold, 27,
                        "VELORA", left, y, GOLD);

                drawText(content, regular, 9,
                        "PREMIUM CAR RENTAL | DRIVE YOUR WAY",
                        left, y - 22, Color.WHITE);

                drawText(content, bold, 15,
                        "BOOKING RECEIPT",
                        left, y - 70, Color.WHITE);

                // BOOKING INFORMATION
                y = 650;

                drawText(content, bold, 13,
                        "BOOKING INFORMATION",
                        left, y, GOLD);

                drawLine(content, left, y - 12, right, y - 12);

                y -= 42;

                drawRow(content, bold, regular,
                        "Booking ID",
                        "#" + booking.getId(), left, y);

                y -= 30;

                String customerName = booking.getUser() != null
                        ? booking.getUser().getName()
                        : "Customer";

                drawRow(content, bold, regular,
                        "Customer Name",
                        customerName, left, y);

                y -= 30;

                String vehicle = "Vehicle information unavailable";

                if (booking.getCar() != null) {
                    vehicle = safe(booking.getCar().getCompany())
                            + " "
                            + safe(booking.getCar().getName());
                }

                drawRow(content, bold, regular,
                        "Vehicle",
                        vehicle, left, y);

                y -= 30;

                drawRow(content, bold, regular,
                        "Pickup Date",
                        String.valueOf(booking.getFromDate()),
                        left, y);

                y -= 30;

                drawRow(content, bold, regular,
                        "Return Date",
                        String.valueOf(booking.getToDate()),
                        left, y);

                y -= 30;

                drawRow(content, bold, regular,
                        "Booking Status",
                        String.valueOf(booking.getStatus()),
                        left, y);

                // PAYMENT INFORMATION
                y -= 58;

                drawText(content, bold, 13,
                        "PAYMENT INFORMATION",
                        left, y, GOLD);

                drawLine(content, left, y - 12, right, y - 12);

                y -= 42;

                drawRow(content, bold, regular,
                        "Payment Method",
                        String.valueOf(booking.getPaymentMethod()),
                        left, y);

                y -= 30;

                drawRow(content, bold, regular,
                        "Payment Status",
                        String.valueOf(booking.getPaymentStatus()),
                        left, y);

                // TOTAL AMOUNT
                y -= 60;

                content.setNonStrokingColor(DARK);
                content.addRect(left, y - 55, right - left, 80);
                content.fill();

                drawText(content, bold, 12,
                        "TOTAL BOOKING AMOUNT",
                        left + 17, y, GOLD);

                BigDecimal amount = booking.getTotalAmount();

                String total = amount == null
                        ? "INR 0"
                        : "INR " + amount.stripTrailingZeros()
                                          .toPlainString();

                drawText(content, bold, 23,
                        total, left + 17, y - 34, Color.WHITE);

                // FOOTER
                drawLine(content, left, 115, right, 115);

                drawText(content, bold, 11,
                        "Thank you for choosing VELORA!",
                        left, 91, GOLD);

                drawText(content, regular, 9,
                        "This document is a booking summary.",
                        left, 72, MUTED);

                drawText(content, regular, 8,
                        "VELORA PREMIUM CAR RENTAL",
                        left, 48, MUTED);
            }

            document.save(output);

            return output.toByteArray();

        } catch (IOException e) {

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to generate booking receipt."
            );
        }
    }

    private void drawText(
            PDPageContentStream content,
            PDType1Font font,
            float size,
            String value,
            float x,
            float y,
            Color color
    ) throws IOException {

        content.beginText();
        content.setFont(font, size);
        content.setNonStrokingColor(color);
        content.newLineAtOffset(x, y);
        content.showText(clean(value));
        content.endText();
    }

    private void drawRow(
            PDPageContentStream content,
            PDType1Font bold,
            PDType1Font regular,
            String label,
            String value,
            float x,
            float y
    ) throws IOException {

        drawText(content, bold, 10,
                label, x, y, MUTED);

        drawText(content, regular, 10,
                truncate(value, 45),
                x + 190, y, DARK);
    }

    private void drawLine(
            PDPageContentStream content,
            float x1,
            float y1,
            float x2,
            float y2
    ) throws IOException {

        content.setStrokingColor(GOLD);
        content.setLineWidth(0.7f);
        content.moveTo(x1, y1);
        content.lineTo(x2, y2);
        content.stroke();
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String truncate(String value, int maxLength) {

        if (value == null) {
            return "";
        }

        if (value.length() <= maxLength) {
            return value;
        }

        return value.substring(0, maxLength - 3) + "...";
    }

    // Standard PDF fonts support a limited character set.
    private String clean(String value) {

        if (value == null) {
            return "";
        }

        return value.replaceAll("[^\\x20-\\x7E]", "?");
    }
}