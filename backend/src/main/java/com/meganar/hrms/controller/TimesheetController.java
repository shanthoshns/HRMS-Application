package com.meganar.hrms.controller;

import com.meganar.hrms.dto.TimesheetDtos.TimesheetRow;
import com.meganar.hrms.dto.TimesheetDtos.TimesheetWeek;
import com.meganar.hrms.service.TimesheetService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Map;

/** Weekly timesheets for a lead's team. Hours derive from attendance; leads approve. */
@RestController
@RequestMapping("/api/teamlead/timesheets")
public class TimesheetController {

    private final TimesheetService timesheetService;

    public TimesheetController(TimesheetService timesheetService) {
        this.timesheetService = timesheetService;
    }

    /** Any date inside the wanted week; defaults to the current week. */
    @GetMapping
    public ResponseEntity<TimesheetWeek> week(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long managerId) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(timesheetService.week(date, managerId));
    }

    @PostMapping("/{employeeId}/approve")
    public ResponseEntity<TimesheetRow> approve(
            @PathVariable Long employeeId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestBody(required = false) Map<String, String> body) {
        return ResponseEntity.ok(timesheetService.approve(
                employeeId, date, body != null ? body.get("remarks") : null));
    }

    @PostMapping("/{employeeId}/reject")
    public ResponseEntity<TimesheetRow> reject(
            @PathVariable Long employeeId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestBody(required = false) Map<String, String> body) {
        return ResponseEntity.ok(timesheetService.reject(
                employeeId, date, body != null ? body.get("remarks") : null));
    }
}
