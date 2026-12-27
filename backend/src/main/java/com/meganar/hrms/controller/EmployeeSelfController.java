package com.meganar.hrms.controller;

import com.meganar.hrms.dto.*;
import com.meganar.hrms.service.EmployeeSelfService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Employee self-service module. Every endpoint here answers "what's mine?" — the caller's
 * own profile, leave, requests, tasks, payslips, reviews and notifications — resolved
 * server-side from the JWT, never from a client-supplied employeeId. Open to any signed-in
 * account with a linked employee record (EMPLOYEE, TEAM_LEAD, MANAGER, HR, ADMIN all use
 * this for "my" data, same as the Team Lead module reuses the Attendance clock).
 */
@RestController
@RequestMapping("/api/me")
public class EmployeeSelfController {

    private final EmployeeSelfService selfService;

    public EmployeeSelfController(EmployeeSelfService selfService) {
        this.selfService = selfService;
    }

    // ---- profile ----

    @GetMapping("/profile")
    public ResponseEntity<EmployeeMeResponse> getProfile() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(selfService.getProfile());
    }

    @PutMapping("/profile")
    public ResponseEntity<EmployeeMeResponse> updateProfile(@Valid @RequestBody UpdateMyProfileRequest request) {
        return ResponseEntity.ok(selfService.updateProfile(request));
    }

    // ---- leave requests ----

    @GetMapping("/leave-requests")
    public ResponseEntity<List<LeaveRequestResponse>> myLeaveRequests() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(selfService.myLeaveRequests());
    }

    @PostMapping("/leave-requests")
    public ResponseEntity<LeaveRequestResponse> applyLeave(@Valid @RequestBody MyLeaveApplyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(selfService.applyLeave(request));
    }

    // ---- requests to HR ----

    @GetMapping("/requests")
    public ResponseEntity<List<EmployeeRequestResponse>> myRequests() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(selfService.myRequests());
    }

    @PostMapping("/requests")
    public ResponseEntity<EmployeeRequestResponse> createMyRequest(
            @Valid @RequestBody MyEmployeeRequestCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(selfService.createMyRequest(request));
    }

    /**
     * Multipart create with an optional attachment (the Figma "New Request" form). The form
     * posts multipart/form-data with the request fields plus an optional 'attachment' file.
     */
    @PostMapping(value = "/requests", consumes = org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<EmployeeRequestResponse> createMyRequestWithFile(
            @org.springframework.web.bind.annotation.RequestParam String subject,
            @org.springframework.web.bind.annotation.RequestParam String requestType,
            @org.springframework.web.bind.annotation.RequestParam(required = false) String priority,
            @org.springframework.web.bind.annotation.RequestParam(required = false) String details,
            @org.springframework.web.bind.annotation.RequestParam(required = false)
                @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE)
                java.time.LocalDate dateNeededBy,
            @org.springframework.web.bind.annotation.RequestParam(required = false)
                org.springframework.web.multipart.MultipartFile attachment) {
        MyEmployeeRequestCreateRequest req = new MyEmployeeRequestCreateRequest();
        req.setSubject(subject);
        req.setRequestType(requestType);
        req.setPriority(priority);
        req.setDetails(details);
        req.setDateNeededBy(dateNeededBy);
        return ResponseEntity.status(HttpStatus.CREATED).body(selfService.createMyRequest(req, attachment));
    }

    // ---- tasks ----

    @GetMapping("/tasks")
    public ResponseEntity<List<MyTaskResponse>> myTasks() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(selfService.myTasks());
    }

    // ---- payslips ----

    @GetMapping("/payslips")
    public ResponseEntity<List<PayrollSalaryResponse>> myPayslips() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(selfService.myPayslips());
    }

    // ---- performance reviews ----

    @GetMapping("/reviews")
    public ResponseEntity<List<MyReviewResponse>> myReviews() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(selfService.myReviews());
    }

    // ---- notifications ----

    @GetMapping("/notifications")
    public ResponseEntity<List<NotificationResponse>> myNotifications() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(selfService.myNotifications());
    }

    @GetMapping("/notifications/unread-count")
    public ResponseEntity<Map<String, Long>> myUnreadNotificationCount() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(Map.of("count", selfService.myUnreadNotificationCount()));
    }

    // ---- attendance history (check-in/out stay on /api/attendance/{me,check-in,check-out}) ----

    @GetMapping("/attendance/log")
    public ResponseEntity<PageResponse<AttendanceResponse>> myAttendanceLog(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(selfService.myAttendanceLog(from, to, status, page, size));
    }

    @GetMapping("/attendance/summary")
    public ResponseEntity<AttendanceSummaryResponse> myAttendanceSummary(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(selfService.myAttendanceSummary(from, to));
    }

    /** Messages posted by this employee's team lead. */
    @org.springframework.web.bind.annotation.GetMapping("/team-messages")
    public org.springframework.http.ResponseEntity<java.util.List<com.meganar.hrms.dto.TeamMessageDtos.MessageResponse>> teamMessages() {
        return org.springframework.http.ResponseEntity.ok(selfService.myTeamMessages());
    }

    /** Employee posts a reply into their team thread (two-way team messaging). */
    @org.springframework.web.bind.annotation.PostMapping("/team-messages")
    public org.springframework.http.ResponseEntity<com.meganar.hrms.dto.TeamMessageDtos.MessageResponse> postTeamMessage(
            @jakarta.validation.Valid @org.springframework.web.bind.annotation.RequestBody
            com.meganar.hrms.dto.TeamMessageDtos.SendRequest req) {
        return org.springframework.http.ResponseEntity
                .status(org.springframework.http.HttpStatus.CREATED)
                .body(selfService.postTeamMessage(req.getBody()));
    }

}
