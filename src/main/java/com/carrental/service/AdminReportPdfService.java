package com.carrental.service;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Service
public class AdminReportPdfService {

    private static final Color GOLD =
            new Color(216, 182, 108);

    private static final Color DARK =
            new Color(25, 29, 36);

    private static final Color MUTED =
            new Color(105, 114, 126);

    private static final Color LIGHT =
            new Color(242, 244, 247);

    private static final ZoneId INDIA_ZONE =
            ZoneId.of("Asia/Kolkata");

    public byte[] generatePdf(
            AdminReportService.DailyReport report
    ) {

        try (
                PDDocument document = new PDDocument();
                ByteArrayOutputStream output =
                        new ByteArrayOutputStream()
        ) {

            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);

            PDType1Font regular = new PDType1Font(
                    Standard14Fonts.FontName.HELVETICA
            );

            PDType1Font bold = new PDType1Font(
                    Standard14Fonts.FontName.HELVETICA_BOLD
            );

            try (
                    PDPageContentStream content =
                            new PDPageContentStream(document, page)
            ) {

                float left = 50;
                float right = 545;

                // HEADER
                content.setNonStrokingColor(DARK);
                content.addRect(0, 680, 595, 162);
                content.fill();

                drawText(
                        content, bold, 28,
                        "VELORA",
                        left, 790, GOLD
                );

                drawText(
                        content, regular, 9,
                        "PREMIUM CAR RENTAL | DRIVE YOUR WAY",
                        left, 768, Color.WHITE
                );

                drawText(
                        content, bold, 17,
                        "DAILY BUSINESS REPORT",
                        left, 720, Color.WHITE
                );

                // REPORT DATE
                String selectedDate = report.reportDate()
                        .format(DateTimeFormatter.ofPattern(
                                "dd-MM-yyyy"
                        ));

                drawText(
                        content, bold, 12,
                        "REPORT DATE: " + selectedDate,
                        left, 645, DARK
                );

                ZonedDateTime generated =
                        ZonedDateTime.now(INDIA_ZONE);

                String generatedDate = generated.format(
                        DateTimeFormatter.ofPattern(
                                "dd-MM-yyyy HH:mm:ss"
                        )
                );

                drawText(
                        content, regular, 9,
                        "Generated on: " + generatedDate
                                + " IST",
                        left, 625, MUTED
                );

                drawLine(
                        content, left, 610, right, 610
                );

                // STATISTICS HEADING
                drawText(
                        content, bold, 14,
                        "",
                        left, 580, GOLD
                );

                // STATISTIC CARDS
                drawCard(
                        content, bold, regular,
                        "TOTAL CARS",
                        String.valueOf(report.totalCars()),
                        left, 510
                );

                drawCard(
                        content, bold, regular,
                        "TODAY'S BOOKINGS",
                        String.valueOf(report.todayBookings()),
                        305, 510
                );

                drawCard(
                        content, bold, regular,
                        "APPROVED TODAY",
                        String.valueOf(report.approvedToday()),
                        left, 405
                );

                drawCard(
                        content, bold, regular,
                        "REJECTED TODAY",
                        String.valueOf(report.rejectedToday()),
                        305, 405
                );

                drawCard(
                        content, bold, regular,
                        "AVAILABLE TODAY",
                        String.valueOf(report.availableToday()),
                        left, 300
                );

                drawCard(
                        content, bold, regular,
                        "TODAY'S REVENUE",
                        formatAmount(report.todayRevenue()),
                        305, 300
                );

                // REPORT NOTES
                drawLine(
                        content, left, 245, right, 245
                );

                drawText(
                        content, bold, 11,
                        "REPORT INFORMATION",
                        left, 220, DARK
                );

                drawText(
                        content, regular, 9,
                        "1. Total cars includes all registered vehicles.",
                        left, 195, MUTED
                );

                drawText(
                        content, regular, 9,
                        "2. Available cars excludes active vehicles reserved on the selected date.",
                        left, 177, MUTED
                );

                drawText(
                        content, regular, 9,
                        "3. Revenue includes payments marked PAID on the selected date.",
                        left, 159, MUTED
                );

                drawText(
                        content, regular, 9,
                        "4. Approved and rejected figures use the status update date.",
                        left, 141, MUTED
                );

                // FOOTER
                drawLine(
                        content, left, 95, right, 95
                );

                drawText(
                        content, bold, 11,
                        "Thank you for using VELORA!",
                        left, 72, GOLD
                );

                drawText(
                        content, regular, 8,
                        "VELORA PREMIUM CAR RENTAL | ADMIN REPORT",
                        left, 53, MUTED
                );
            }

            document.save(output);

            return output.toByteArray();

        } catch (IOException e) {

            throw new RuntimeException(
                    "Unable to generate admin report PDF.",
                    e
            );
        }
    }

    private void drawCard(
            PDPageContentStream content,
            PDType1Font bold,
            PDType1Font regular,
            String label,
            String value,
            float x,
            float y
    ) throws IOException {

        content.setNonStrokingColor(LIGHT);
        content.addRect(x, y, 240, 82);
        content.fill();

        content.setNonStrokingColor(GOLD);
        content.addRect(x, y, 4, 82);
        content.fill();

        drawText(
                content, bold, 9,
                label, x + 15, y + 57, MUTED
        );

        drawText(
                content, bold, 21,
                value, x + 15, y + 23, DARK
        );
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

    private void drawLine(
            PDPageContentStream content,
            float x1,
            float y1,
            float x2,
            float y2
    ) throws IOException {

        content.setStrokingColor(GOLD);
        content.setLineWidth(0.8f);

        content.moveTo(x1, y1);
        content.lineTo(x2, y2);

        content.stroke();
    }

    private String formatAmount(BigDecimal amount) {

        if (amount == null) {
            amount = BigDecimal.ZERO;
        }

        NumberFormat formatter =
                NumberFormat.getNumberInstance(
                        new Locale("en", "IN")
                );

        formatter.setMinimumFractionDigits(2);
        formatter.setMaximumFractionDigits(2);

        return "INR " + formatter.format(amount);
    }

    private String clean(String value) {

        if (value == null) {
            return "";
        }

        return value.replaceAll("[^\\x20-\\x7E]", "?");
    }
}