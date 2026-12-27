package com.meganar.hrms.dto;

import java.time.LocalDate;
import java.util.List;

/** Weekly timesheet shapes. Hours are derived from attendance, never typed in. */
public final class TimesheetDtos {

    private TimesheetDtos() {
    }

    /** One employee's week: seven daily figures plus the review outcome. */
    public static class TimesheetRow {
        private Long employeeId;
        private String employeeName;
        private String roleTitle;
        private LocalDate weekStart;

        /** Mon→Sun worked hours, e.g. 7.5. Always seven entries. */
        private List<Double> dailyHours;
        private double totalHours;

        private String status;          // PENDING | APPROVED | REJECTED
        private String reviewedByName;
        private String remarks;

        public Long getEmployeeId() { return employeeId; }
        public void setEmployeeId(Long employeeId) { this.employeeId = employeeId; }
        public String getEmployeeName() { return employeeName; }
        public void setEmployeeName(String employeeName) { this.employeeName = employeeName; }
        public String getRoleTitle() { return roleTitle; }
        public void setRoleTitle(String roleTitle) { this.roleTitle = roleTitle; }
        public LocalDate getWeekStart() { return weekStart; }
        public void setWeekStart(LocalDate weekStart) { this.weekStart = weekStart; }
        public List<Double> getDailyHours() { return dailyHours; }
        public void setDailyHours(List<Double> dailyHours) { this.dailyHours = dailyHours; }
        public double getTotalHours() { return totalHours; }
        public void setTotalHours(double totalHours) { this.totalHours = totalHours; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getReviewedByName() { return reviewedByName; }
        public void setReviewedByName(String reviewedByName) { this.reviewedByName = reviewedByName; }
        public String getRemarks() { return remarks; }
        public void setRemarks(String remarks) { this.remarks = remarks; }
    }

    /** The whole week for a team. */
    public static class TimesheetWeek {
        private LocalDate weekStart;
        private LocalDate weekEnd;
        private List<TimesheetRow> rows;

        public TimesheetWeek() {
        }

        public TimesheetWeek(LocalDate weekStart, LocalDate weekEnd, List<TimesheetRow> rows) {
            this.weekStart = weekStart;
            this.weekEnd = weekEnd;
            this.rows = rows;
        }

        public LocalDate getWeekStart() { return weekStart; }
        public void setWeekStart(LocalDate weekStart) { this.weekStart = weekStart; }
        public LocalDate getWeekEnd() { return weekEnd; }
        public void setWeekEnd(LocalDate weekEnd) { this.weekEnd = weekEnd; }
        public List<TimesheetRow> getRows() { return rows; }
        public void setRows(List<TimesheetRow> rows) { this.rows = rows; }
    }
}
