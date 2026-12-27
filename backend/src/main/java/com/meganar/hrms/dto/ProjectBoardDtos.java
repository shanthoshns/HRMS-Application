package com.meganar.hrms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Request/response shapes for the Project Board. Grouped to keep related types together. */
public final class ProjectBoardDtos {

    private ProjectBoardDtos() {
    }

    // ------------------------------------------------------------- requests

    public static class ProjectRequest {
        @NotBlank(message = "Project name is required")
        private String name;
        private String description;
        private LocalDate deadline;
        private String priority;   // LOW | MEDIUM | HIGH
        private String status;     // ON_TRACK | AT_RISK | COMPLETED

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public LocalDate getDeadline() { return deadline; }
        public void setDeadline(LocalDate deadline) { this.deadline = deadline; }
        public String getPriority() { return priority; }
        public void setPriority(String priority) { this.priority = priority; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
    }

    public static class TaskRequest {
        @NotNull(message = "Project is required")
        private Long projectId;
        @NotBlank(message = "Task title is required")
        private String title;
        private String description;
        private Long assigneeId;
        private String status;     // TODO | IN_PROGRESS | DONE
        private String priority;   // LOW | MEDIUM | HIGH
        private LocalDate dueDate;

        public Long getProjectId() { return projectId; }
        public void setProjectId(Long projectId) { this.projectId = projectId; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public Long getAssigneeId() { return assigneeId; }
        public void setAssigneeId(Long assigneeId) { this.assigneeId = assigneeId; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getPriority() { return priority; }
        public void setPriority(String priority) { this.priority = priority; }
        public LocalDate getDueDate() { return dueDate; }
        public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
    }

    // ------------------------------------------------------------ responses

    public static class ProjectResponse {
        private Long projectId;
        private String name;
        private String description;
        private LocalDate deadline;
        private String priority;
        private String status;
        private long taskCount;
        private long doneCount;
        /** Completed tasks as a percentage — drives the progress bar. */
        private int progress;

        public Long getProjectId() { return projectId; }
        public void setProjectId(Long projectId) { this.projectId = projectId; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public LocalDate getDeadline() { return deadline; }
        public void setDeadline(LocalDate deadline) { this.deadline = deadline; }
        public String getPriority() { return priority; }
        public void setPriority(String priority) { this.priority = priority; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public long getTaskCount() { return taskCount; }
        public void setTaskCount(long taskCount) { this.taskCount = taskCount; }
        public long getDoneCount() { return doneCount; }
        public void setDoneCount(long doneCount) { this.doneCount = doneCount; }
        public int getProgress() { return progress; }
        public void setProgress(int progress) { this.progress = progress; }
    }

    public static class TaskResponse {
        private Long taskId;
        private Long projectId;
        private String projectName;
        private String title;
        private String description;
        private Long assigneeId;
        private String assigneeName;
        private String status;
        private String priority;
        private LocalDate dueDate;

        public Long getTaskId() { return taskId; }
        public void setTaskId(Long taskId) { this.taskId = taskId; }
        public Long getProjectId() { return projectId; }
        public void setProjectId(Long projectId) { this.projectId = projectId; }
        public String getProjectName() { return projectName; }
        public void setProjectName(String projectName) { this.projectName = projectName; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public Long getAssigneeId() { return assigneeId; }
        public void setAssigneeId(Long assigneeId) { this.assigneeId = assigneeId; }
        public String getAssigneeName() { return assigneeName; }
        public void setAssigneeName(String assigneeName) { this.assigneeName = assigneeName; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getPriority() { return priority; }
        public void setPriority(String priority) { this.priority = priority; }
        public LocalDate getDueDate() { return dueDate; }
        public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
    }

    /** Whole board in one payload: projects plus tasks grouped by Kanban column. */
    public static class BoardResponse {
        private List<ProjectResponse> projects;
        private Map<String, List<TaskResponse>> tasksByStatus;

        public BoardResponse() {
        }

        public BoardResponse(List<ProjectResponse> projects, Map<String, List<TaskResponse>> tasksByStatus) {
            this.projects = projects;
            this.tasksByStatus = tasksByStatus;
        }

        public List<ProjectResponse> getProjects() { return projects; }
        public void setProjects(List<ProjectResponse> projects) { this.projects = projects; }
        public Map<String, List<TaskResponse>> getTasksByStatus() { return tasksByStatus; }
        public void setTasksByStatus(Map<String, List<TaskResponse>> t) { this.tasksByStatus = t; }
    }
}
