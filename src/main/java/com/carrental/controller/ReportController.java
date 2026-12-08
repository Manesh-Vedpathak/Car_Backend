package com.carrental.controller;

import com.carrental.service.AdminReportService;
import com.carrental.service.AdminReportPdfService;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/admin/reports")
public class ReportController {

    private final AdminReportService reportService;
    private final AdminReportPdfService pdfService;

    public ReportController(
            AdminReportService reportService,
            AdminReportPdfService pdfService
    ) {
        this.reportService = reportService;
        this.pdfService = pdfService;
    }

    // =====================================
    // GET DAILY REPORT SUMMARY
    // =====================================

    @GetMapping("/summary")
    public ResponseEntity<AdminReportService.DailyReport> summary(
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date
    ) {

        validateDate(date);

        return ResponseEntity.ok(
                reportService.generateDailyReport(date)
        );
    }

    // =====================================
    // DOWNLOAD DAILY PDF REPORT
    // =====================================

    @GetMapping("/pdf")
    public ResponseEntity<byte[]> downloadPdf(
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date
    ) {

        validateDate(date);

        AdminReportService.DailyReport report =
                reportService.generateDailyReport(date);

        byte[] pdf = pdfService.generatePdf(report);

        String filename =
                "Velora-Daily-Report-" + date + ".pdf";

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + filename + "\""
                )
                .contentLength(pdf.length)
                .body(pdf);
    }

    private void validateDate(LocalDate date) {

        if (date == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Report date is required."
            );
        }

        if (date.isAfter(LocalDate.now(
                java.time.ZoneId.of("Asia/Kolkata")
        ))) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Future date reports are not available."
            );
        }
    }
}