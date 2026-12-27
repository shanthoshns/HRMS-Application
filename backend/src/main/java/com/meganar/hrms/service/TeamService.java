package com.meganar.hrms.service;

import com.meganar.hrms.dto.TeamMemberResponse;
import com.meganar.hrms.entity.Employee;
import com.meganar.hrms.exception.ResourceNotFoundException;
import com.meganar.hrms.repository.EmployeeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Team Lead module — team composition.
 *
 * A "team member" is an ordinary HR employee whose manager_id points at the lead, so the
 * Team Lead and HR/Admin screens read the exact same rows. Adding an employee in HR makes
 * them assignable here immediately; there is no separate team_members table.
 */
@Service
public class TeamService {

    private final EmployeeRepository employeeRepository;
    private final CurrentUserService currentUserService;

    public TeamService(EmployeeRepository employeeRepository, CurrentUserService currentUserService) {
        this.employeeRepository = employeeRepository;
        this.currentUserService = currentUserService;
    }

    /** The signed-in team lead's own direct reports. */
    @Transactional(readOnly = true)
    public List<TeamMemberResponse> myTeam() {
        Employee me = currentUserService.requireCurrentEmployee();
        return teamOf(me.getEmployeeId());
    }

    /** Direct reports of a given lead — used by HR/Admin to review any team. */
    @Transactional(readOnly = true)
    public List<TeamMemberResponse> teamOf(Long managerId) {
        return employeeRepository.findTeamOf(managerId).stream()
                .map(this::toResponse)
                .toList();
    }

    /** All employees flagged as team leads. */
    @Transactional(readOnly = true)
    public List<TeamMemberResponse> leads() {
        return employeeRepository.findLeads().stream().map(this::toResponse).toList();
    }

    /** Employee ids of the signed-in lead's team — the scope filter for team-only data. */
    @Transactional(readOnly = true)
    public List<Long> myTeamEmployeeIds() {
        Employee me = currentUserService.requireCurrentEmployee();
        return employeeRepository.findTeamOf(me.getEmployeeId()).stream()
                .map(Employee::getEmployeeId)
                .toList();
    }

    /** Assigns (or clears, when managerId is null) an employee's reporting lead. */
    @Transactional
    public TeamMemberResponse assignManager(Long employeeId, Long managerId) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Employee not found with id: " + employeeId));

        if (managerId == null) {
            employee.setManager(null);
        } else {
            if (managerId.equals(employeeId)) {
                throw new com.meganar.hrms.exception.InvalidOperationException(
                        "An employee cannot report to themselves");
            }
            Employee manager = employeeRepository.findById(managerId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Manager not found with id: " + managerId));
            employee.setManager(manager);
        }
        return toResponse(employeeRepository.save(employee));
    }

    private TeamMemberResponse toResponse(Employee e) {
        return new TeamMemberResponse(
                e.getEmployeeId(),
                e.getFullName(),
                e.getEmail(),
                e.getPhone(),
                e.getDepartment() != null ? e.getDepartment().getName() : null,
                e.getRoleTitle(),
                e.getStatus() != null ? e.getStatus().name() : null,
                e.getJoiningDate());
    }
}
