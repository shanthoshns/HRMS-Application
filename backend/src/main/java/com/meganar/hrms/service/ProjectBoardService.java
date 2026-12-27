package com.meganar.hrms.service;

import com.meganar.hrms.dto.ProjectBoardDtos.*;
import com.meganar.hrms.entity.Employee;
import com.meganar.hrms.entity.Project;
import com.meganar.hrms.entity.Task;
import com.meganar.hrms.exception.InvalidOperationException;
import com.meganar.hrms.exception.ResourceNotFoundException;
import com.meganar.hrms.repository.EmployeeRepository;
import com.meganar.hrms.repository.ProjectRepository;
import com.meganar.hrms.repository.TaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Project Board — projects owned by a team lead and the Kanban of their tasks.
 * Tasks are assigned to ordinary HR employees, so the board and HR share one people list.
 */
@Service
public class ProjectBoardService {

    /** Fixed Kanban column order; every column is always present, even when empty. */
    private static final List<Task.Status> COLUMNS =
            List.of(Task.Status.TODO, Task.Status.IN_PROGRESS, Task.Status.DONE);

    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final EmployeeRepository employeeRepository;
    private final CurrentUserService currentUserService;

    public ProjectBoardService(ProjectRepository projectRepository,
                               TaskRepository taskRepository,
                               EmployeeRepository employeeRepository,
                               CurrentUserService currentUserService) {
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.employeeRepository = employeeRepository;
        this.currentUserService = currentUserService;
    }

    @Transactional(readOnly = true)
    public BoardResponse board(Long ownerIdOrNull) {
        Long ownerId = resolveOwner(ownerIdOrNull);

        List<ProjectResponse> projects = projectRepository.findByOwner(ownerId).stream()
                .map(this::toProjectResponse)
                .toList();

        Map<String, List<TaskResponse>> byStatus = new LinkedHashMap<>();
        for (Task.Status s : COLUMNS) byStatus.put(s.name(), new ArrayList<>());
        for (Task t : taskRepository.findByProjectOwner(ownerId)) {
            byStatus.get(t.getStatus().name()).add(toTaskResponse(t));
        }

        return new BoardResponse(projects, byStatus);
    }

    // ---------------------------------------------------------------- projects

    @Transactional
    public ProjectResponse createProject(ProjectRequest req) {
        Employee me = currentUserService.requireCurrentEmployee();

        Project p = new Project();
        p.setOwner(me);
        applyProject(p, req);
        return toProjectResponse(projectRepository.save(p));
    }

    @Transactional
    public ProjectResponse updateProject(Long id, ProjectRequest req) {
        Project p = ownedProject(id);
        applyProject(p, req);
        return toProjectResponse(projectRepository.save(p));
    }

    /** Deleting a project cascades to its tasks (ON DELETE CASCADE). */
    @Transactional
    public void deleteProject(Long id) {
        projectRepository.delete(ownedProject(id));
    }

    // ------------------------------------------------------------------ tasks

    @Transactional
    public TaskResponse createTask(TaskRequest req) {
        Project project = ownedProject(req.getProjectId());

        Task t = new Task();
        t.setProject(project);
        applyTask(t, req);
        return toTaskResponse(taskRepository.save(t));
    }

    @Transactional
    public TaskResponse updateTask(Long id, TaskRequest req) {
        Task t = ownedTask(id);
        if (req.getProjectId() != null
                && !req.getProjectId().equals(t.getProject().getProjectId())) {
            t.setProject(ownedProject(req.getProjectId()));
        }
        applyTask(t, req);
        return toTaskResponse(taskRepository.save(t));
    }

    /** Moves a task between Kanban columns. */
    @Transactional
    public TaskResponse moveTask(Long id, String status) {
        Task t = ownedTask(id);
        t.setStatus(parseTaskStatus(status));
        return toTaskResponse(taskRepository.save(t));
    }

    @Transactional
    public void deleteTask(Long id) {
        taskRepository.delete(ownedTask(id));
    }

    // -------------------------------------------------------------- internals

    /** HR/Admin may inspect another lead's board; a lead only ever sees their own. */
    private Long resolveOwner(Long requested) {
        if (requested != null
                && (currentUserService.hasRole("ADMIN") || currentUserService.hasRole("HR"))) {
            return requested;
        }
        return currentUserService.requireCurrentEmployee().getEmployeeId();
    }

    private Project ownedProject(Long id) {
        Project p = projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + id));
        assertOwned(p);
        return p;
    }

    private Task ownedTask(Long id) {
        Task t = taskRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found with id: " + id));
        if (t.getProject() != null) assertOwned(t.getProject());
        return t;
    }

    private void assertOwned(Project p) {
        if (currentUserService.hasRole("ADMIN") || currentUserService.hasRole("HR")) return;
        Employee me = currentUserService.requireCurrentEmployee();
        if (p.getOwner() == null || !me.getEmployeeId().equals(p.getOwner().getEmployeeId())) {
            throw new InvalidOperationException("This project belongs to another team lead");
        }
    }

    private void applyProject(Project p, ProjectRequest req) {
        p.setName(req.getName().trim());
        p.setDescription(req.getDescription());
        p.setDeadline(req.getDeadline());
        if (req.getPriority() != null && !req.getPriority().isBlank()) {
            p.setPriority(parseEnum(Project.Priority.class, req.getPriority(), "priority"));
        }
        if (req.getStatus() != null && !req.getStatus().isBlank()) {
            p.setStatus(parseEnum(Project.Status.class, req.getStatus(), "status"));
        }
    }

    private void applyTask(Task t, TaskRequest req) {
        t.setTitle(req.getTitle().trim());
        t.setDescription(req.getDescription());
        t.setDueDate(req.getDueDate());
        if (req.getStatus() != null && !req.getStatus().isBlank()) {
            t.setStatus(parseTaskStatus(req.getStatus()));
        }
        if (req.getPriority() != null && !req.getPriority().isBlank()) {
            t.setPriority(parseEnum(Task.Priority.class, req.getPriority(), "priority"));
        }
        if (req.getAssigneeId() == null) {
            t.setAssignee(null);
        } else {
            t.setAssignee(employeeRepository.findById(req.getAssigneeId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Assignee not found with id: " + req.getAssigneeId())));
        }
    }

    private Task.Status parseTaskStatus(String raw) {
        return parseEnum(Task.Status.class, raw, "status");
    }

    private <E extends Enum<E>> E parseEnum(Class<E> type, String raw, String label) {
        try {
            return Enum.valueOf(type, raw.trim().toUpperCase().replace(' ', '_'));
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw new InvalidOperationException("Unknown " + label + ": " + raw);
        }
    }

    private ProjectResponse toProjectResponse(Project p) {
        long total = taskRepository.countByProject_ProjectId(p.getProjectId());
        long done = taskRepository.countByProject_ProjectIdAndStatus(p.getProjectId(), Task.Status.DONE);

        ProjectResponse dto = new ProjectResponse();
        dto.setProjectId(p.getProjectId());
        dto.setName(p.getName());
        dto.setDescription(p.getDescription());
        dto.setDeadline(p.getDeadline());
        dto.setPriority(p.getPriority().name());
        dto.setStatus(p.getStatus().name());
        dto.setTaskCount(total);
        dto.setDoneCount(done);
        dto.setProgress(total == 0 ? 0 : (int) Math.round((done * 100.0) / total));
        return dto;
    }

    private TaskResponse toTaskResponse(Task t) {
        TaskResponse dto = new TaskResponse();
        dto.setTaskId(t.getTaskId());
        dto.setProjectId(t.getProject() != null ? t.getProject().getProjectId() : null);
        dto.setProjectName(t.getProject() != null ? t.getProject().getName() : null);
        dto.setTitle(t.getTitle());
        dto.setDescription(t.getDescription());
        dto.setAssigneeId(t.getAssignee() != null ? t.getAssignee().getEmployeeId() : null);
        dto.setAssigneeName(t.getAssignee() != null ? t.getAssignee().getFullName() : null);
        dto.setStatus(t.getStatus().name());
        dto.setPriority(t.getPriority().name());
        dto.setDueDate(t.getDueDate());
        return dto;
    }
}
