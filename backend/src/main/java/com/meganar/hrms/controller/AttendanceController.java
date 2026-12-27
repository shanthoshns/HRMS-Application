package com.meganar.hrms.controller;

import com.meganar.hrms.dto.AttendanceMarkRequest;
import com.meganar.hrms.dto.AttendanceResponse;
import com.meganar.hrms.dto.AttendanceSummaryResponse;
import com.meganar.hrms.dto.PageResponse;
import com.meganar.hrms.service.AttendanceService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/attendance")
public class AttendanceController {

    private final AttendanceService attendanceService;

    public AttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    /**
     * The signed-in employee's own record for a day (defaults to today).
     * The clock panel calls this on load so check-in/out survives a refresh.
     */
    @GetMapping("/me")
    public ResponseEntity<AttendanceResponse> getMyRecord(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(attendanceService.getMyRecord(date));
    }

    @PostMapping("/check-in")
    public ResponseEntity<AttendanceResponse> checkIn(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(attendanceService.checkIn(date));
    }

    @PostMapping("/check-out")
    public ResponseEntity<AttendanceResponse> checkOut(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(attendanceService.checkOut(date));
    }

    /** Marking grid for a day: one row per active employee, saved record or proposal. */
    @GetMapping("/daily")
    public ResponseEntity<List<AttendanceResponse>> getDaily(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(attendanceService.getDailyRoster(date));
    }

    /** Bulk save of the marking grid. */
    @PostMapping("/mark")
    public ResponseEntity<List<AttendanceResponse>> mark(
            @Valid @RequestBody AttendanceMarkRequest request) {
        return ResponseEntity.ok(attendanceService.mark(request));
    }

    /** Paged attendance log: /api/attendance/log?employeeId=3&from=2026-07-01&status=PRESENT */
    @GetMapping("/log")
    public ResponseEntity<PageResponse<AttendanceResponse>> getLog(
            @RequestParam(required = false) Long employeeId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(attendanceService.getLog(employeeId, from, to, status, page, size));
    }

    /**
     * Attendance history totals for a date range (defaults to the last 30 days).
     * Per employee when employeeId is supplied, otherwise company-wide.
     */
    @GetMapping("/summary")
    public ResponseEntity<AttendanceSummaryResponse> getSummary(
            @RequestParam(required = false) Long employeeId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(attendanceService.getSummary(employeeId, from, to));
    }
}
