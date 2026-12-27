package com.meganar.hrms.controller;

import com.meganar.hrms.dto.DepartmentRequest;
import com.meganar.hrms.dto.DepartmentResponse;
import com.meganar.hrms.service.DepartmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/departments")
public class DepartmentController {

    private final DepartmentService departmentService;

    public DepartmentController(DepartmentService departmentService) {
        this.departmentService = departmentService;
    }

    @GetMapping
    public ResponseEntity<List<DepartmentResponse>> getAll() {
        return ResponseEntity.ok(departmentService.getAll());
    }

    @PostMapping
    public ResponseEntity<DepartmentResponse> create(@Valid @RequestBody DepartmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(departmentService.create(request.getName(), request.getHeadEmployeeId()));
    }

    /** Set or clear a department's head (body: { "headEmployeeId": <id or null> }). */
    @PutMapping("/{id}/head")
    public ResponseEntity<DepartmentResponse> setHead(@PathVariable Long id,
                                                      @RequestBody DepartmentRequest request) {
        return ResponseEntity.ok(departmentService.setHead(id, request.getHeadEmployeeId()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        departmentService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
