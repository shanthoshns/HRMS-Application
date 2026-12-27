package com.meganar.hrms.controller;

import com.meganar.hrms.dto.EmployeeCreatedResponse;
import com.meganar.hrms.dto.EmployeeRequest;
import com.meganar.hrms.dto.EmployeeResponse;
import com.meganar.hrms.dto.PageResponse;
import com.meganar.hrms.service.EmployeeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/employees")
public class EmployeeController {

    private final EmployeeService employeeService;

    public EmployeeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    /**
     * Paged listing with search and filters.
     * e.g. /api/employees?search=riy&departmentId=1&status=ACTIVE&page=0&size=10
     */
    @GetMapping
    public ResponseEntity<PageResponse<EmployeeResponse>> getAll(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "employeeId") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {
        return ResponseEntity.ok(
                employeeService.search(search, departmentId, status, page, size, sortBy, direction));
    }

    /**
     * Unpaged roster for other modules (Attendance, Payroll, Reports) and dropdowns.
     */
    @GetMapping("/lookup")
    public ResponseEntity<List<EmployeeResponse>> getLookup() {
        return ResponseEntity.ok(employeeService.getLookup());
    }

    @GetMapping("/{id}")
    public ResponseEntity<EmployeeResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(employeeService.getById(id));
    }

    /**
     * Creates the employee, provisions their login account and emails the credentials.
     * The response reports the provisioning outcome separately, because the account can
     * exist even when the email did not go out.
     */
    @PostMapping
    public ResponseEntity<EmployeeCreatedResponse> create(@Valid @RequestBody EmployeeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(employeeService.create(request));
    }

    /**
     * Issues a fresh temporary password and re-sends the welcome email — for when
     * delivery failed, or for employees created before provisioning existed.
     */
    @PostMapping("/{id}/resend-credentials")
    public ResponseEntity<EmployeeCreatedResponse> resendCredentials(@PathVariable Long id) {
        return ResponseEntity.ok(employeeService.resendCredentials(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<EmployeeResponse> update(@PathVariable Long id,
                                                   @Valid @RequestBody EmployeeRequest request) {
        return ResponseEntity.ok(employeeService.update(id, request));
    }

    /**
     * Promote or demote a team lead.
     * Body: { "teamLead": true|false }
     */
    @PutMapping("/{id}/team-lead")
    public ResponseEntity<EmployeeResponse> setTeamLead(@PathVariable Long id,
                                                        @RequestBody Map<String, Boolean> body) {
        return ResponseEntity.ok(
                employeeService.setTeamLead(id, Boolean.TRUE.equals(body.get("teamLead"))));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        employeeService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
