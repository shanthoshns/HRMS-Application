package com.meganar.hrms.service;

import com.meganar.hrms.dto.DepartmentResponse;
import com.meganar.hrms.entity.Department;
import com.meganar.hrms.entity.Employee;
import com.meganar.hrms.exception.InvalidOperationException;
import com.meganar.hrms.exception.ResourceNotFoundException;
import com.meganar.hrms.repository.DepartmentRepository;
import com.meganar.hrms.repository.EmployeeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;

    public DepartmentService(DepartmentRepository departmentRepository, EmployeeRepository employeeRepository) {
        this.departmentRepository = departmentRepository;
        this.employeeRepository = employeeRepository;
    }

    @Transactional(readOnly = true)
    public List<DepartmentResponse> getAll() {
        return departmentRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    /**
     * Creates a department. The head is an optional real employee — when supplied, the head
     * name is resolved from that employee so it's always accurate (not free text).
     */
    @Transactional
    public DepartmentResponse create(String name, Long headEmployeeId) {
        Department department = new Department();
        department.setName(name);
        applyHead(department, headEmployeeId);
        return toResponse(departmentRepository.save(department));
    }

    /** Sets or clears a department's head. Pass null to clear it. */
    @Transactional
    public DepartmentResponse setHead(Long departmentId, Long headEmployeeId) {
        Department department = departmentRepository.findById(departmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));
        applyHead(department, headEmployeeId);
        return toResponse(departmentRepository.save(department));
    }

    @Transactional
    public void delete(Long id) {
        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));

        long employeeCount = employeeRepository.countByDepartment_DepartmentId(id);
        if (employeeCount > 0) {
            throw new InvalidOperationException(
                    "Cannot delete " + department.getName() + ": " + employeeCount
                            + (employeeCount == 1 ? " employee is" : " employees are")
                            + " still assigned to it. Reassign or remove them first.");
        }

        departmentRepository.detachJobPostings(id);
        departmentRepository.delete(department);
    }

    // ------------------------------------------------------------- internals

    /**
     * Links (or clears) the head. The stored head_name is kept in sync with the chosen
     * employee's real name, so the display can never drift into a stale/"random" value.
     */
    private void applyHead(Department department, Long headEmployeeId) {
        if (headEmployeeId == null) {
            department.setHeadEmployeeId(null);
            department.setHeadName(null);
            return;
        }
        Employee head = employeeRepository.findById(headEmployeeId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Employee not found with id: " + headEmployeeId));
        department.setHeadEmployeeId(head.getEmployeeId());
        department.setHeadName(head.getFullName());
    }

    private DepartmentResponse toResponse(Department d) {
        long count = employeeRepository.countByDepartment_DepartmentId(d.getDepartmentId());

        // Resolve the head from the linked employee so the name is always current. If the
        // head employee was deleted, fall back to null rather than showing a stale name.
        String headName = null;
        Long headId = d.getHeadEmployeeId();
        if (headId != null) {
            headName = employeeRepository.findById(headId)
                    .map(Employee::getFullName)
                    .orElse(null);
            if (headName == null) headId = null;   // linked employee no longer exists
        }

        return DepartmentResponse.builder()
                .departmentId(d.getDepartmentId())
                .name(d.getName())
                .headName(headName)
                .headEmployeeId(headId)
                .employeeCount(count)
                .build();
    }
}
