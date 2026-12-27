package com.meganar.hrms.controller;

import com.meganar.hrms.dto.LeaveRequestResponse;
import com.meganar.hrms.dto.TeamLeadDashboardResponse;
import com.meganar.hrms.dto.TeamMemberResponse;
import com.meganar.hrms.service.TeamLeadService;
import com.meganar.hrms.service.TeamService;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Team Lead module API. Gated to TEAM_LEAD / MANAGER (and ADMIN / HR for oversight)
 * in SecurityConfig. Reads and writes the same hrms_db tables the HR/Admin site uses,
 * so anything a lead does here is immediately visible to HR.
 */
@RestController
@RequestMapping("/api/teamlead")
public class TeamLeadController {

    private final TeamService teamService;
    private final TeamLeadService teamLeadService;

    public TeamLeadController(TeamService teamService, TeamLeadService teamLeadService) {
        this.teamService = teamService;
        this.teamLeadService = teamLeadService;
    }

    /** Manager Dashboard: stat cards + team list. */
    @GetMapping("/dashboard")
    public ResponseEntity<TeamLeadDashboardResponse> dashboard(
            @RequestParam(required = false) Long managerId) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(teamLeadService.dashboardFor(managerId));
    }

    /** Leave requests raised by the signed-in lead's team. */
    @GetMapping("/leave-requests")
    public ResponseEntity<List<LeaveRequestResponse>> teamLeaves() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(teamLeadService.teamLeaves());
    }

    @PostMapping("/leave-requests/{id}/approve")
    public ResponseEntity<LeaveRequestResponse> approveLeave(@PathVariable Long id) {
        return ResponseEntity.ok(teamLeadService.approve(id));
    }

    @PostMapping("/leave-requests/{id}/reject")
    public ResponseEntity<LeaveRequestResponse> rejectLeave(@PathVariable Long id) {
        return ResponseEntity.ok(teamLeadService.reject(id));
    }

    /** Endorse and hand the final decision to HR (status APPROVED_BY_TL). */
    @PostMapping("/leave-requests/{id}/move-to-hr")
    public ResponseEntity<LeaveRequestResponse> moveLeaveToHr(@PathVariable Long id) {
        return ResponseEntity.ok(teamLeadService.moveToHr(id));
    }

    /** The signed-in team lead's direct reports. */
    @GetMapping("/my-team")
    public ResponseEntity<List<TeamMemberResponse>> myTeam() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(teamService.myTeam());
    }

    /** Employees marked as team leads — powers the "Viewing team of" picker. */
    @GetMapping("/leads")
    public ResponseEntity<List<TeamMemberResponse>> leads() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(teamService.leads());
    }

    /** Any lead's team — for HR/Admin oversight. */
    @GetMapping("/team/{managerId}")
    public ResponseEntity<List<TeamMemberResponse>> teamOf(@PathVariable Long managerId) {
        return ResponseEntity.ok(teamService.teamOf(managerId));
    }

    /**
     * Assign or clear an employee's reporting lead.
     * Body: { "managerId": <employeeId or null> }
     */
    @PutMapping("/employees/{employeeId}/manager")
    public ResponseEntity<TeamMemberResponse> assignManager(
            @PathVariable Long employeeId,
            @RequestBody Map<String, Long> body) {
        return ResponseEntity.ok(teamService.assignManager(employeeId, body.get("managerId")));
    }

    // --------------------------------------------------------- team messages

    /** Team lead posts a message to their team. */
    @org.springframework.web.bind.annotation.PostMapping("/messages")
    public org.springframework.http.ResponseEntity<com.meganar.hrms.dto.TeamMessageDtos.MessageResponse> postMessage(
            @jakarta.validation.Valid @org.springframework.web.bind.annotation.RequestBody
            com.meganar.hrms.dto.TeamMessageDtos.SendRequest req) {
        return org.springframework.http.ResponseEntity
                .status(org.springframework.http.HttpStatus.CREATED)
                .body(teamLeadService.postTeamMessage(req.getBody()));
    }

    /** Messages for the caller's team (a lead sees their thread; a member sees their lead's). */
    @org.springframework.web.bind.annotation.GetMapping("/messages")
    public org.springframework.http.ResponseEntity<java.util.List<com.meganar.hrms.dto.TeamMessageDtos.MessageResponse>> messages() {
        return org.springframework.http.ResponseEntity.ok(teamLeadService.teamMessages());
    }

}
