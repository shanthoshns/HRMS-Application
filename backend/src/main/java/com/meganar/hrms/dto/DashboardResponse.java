package com.meganar.hrms.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * Everything the Dashboard screen renders, in a single payload.
 * One request instead of four keeps the four stat cards and the two lists
 * consistent with each other — they are all read inside the same transaction.
 */
public class DashboardResponse {

    private Stats stats;
    private Recruitment recruitment;
    private List<RecentEmployee> recentEmployees;
    private List<PendingLeave> pendingLeaveRequests;

    /** Change fingerprint of the underlying tables — see EmployeeRepository#findDashboardFingerprint. */
    private String version;

    public DashboardResponse() {
    }

    public DashboardResponse(Stats stats,
                             Recruitment recruitment,
                             List<RecentEmployee> recentEmployees,
                             List<PendingLeave> pendingLeaveRequests,
                             String version) {
        this.stats = stats;
        this.recruitment = recruitment;
        this.recentEmployees = recentEmployees;
        this.pendingLeaveRequests = pendingLeaveRequests;
        this.version = version;
    }

    public Recruitment getRecruitment() {
        return recruitment;
    }

    public void setRecruitment(Recruitment recruitment) {
        this.recruitment = recruitment;
    }

    public Stats getStats() {
        return stats;
    }

    public void setStats(Stats stats) {
        this.stats = stats;
    }

    public List<RecentEmployee> getRecentEmployees() {
        return recentEmployees;
    }

    public void setRecentEmployees(List<RecentEmployee> recentEmployees) {
        this.recentEmployees = recentEmployees;
    }

    public List<PendingLeave> getPendingLeaveRequests() {
        return pendingLeaveRequests;
    }

    public void setPendingLeaveRequests(List<PendingLeave> pendingLeaveRequests) {
        this.pendingLeaveRequests = pendingLeaveRequests;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    // ---------------------------------------------------------------- Stats

    public static class Stats {
        private long totalEmployees;
        private long presentToday;
        private long onLeave;
        private long pendingRequests;

        public Stats() {
        }

        public Stats(long totalEmployees, long presentToday, long onLeave, long pendingRequests) {
            this.totalEmployees = totalEmployees;
            this.presentToday = presentToday;
            this.onLeave = onLeave;
            this.pendingRequests = pendingRequests;
        }

        public long getTotalEmployees() {
            return totalEmployees;
        }

        public void setTotalEmployees(long totalEmployees) {
            this.totalEmployees = totalEmployees;
        }

        public long getPresentToday() {
            return presentToday;
        }

        public void setPresentToday(long presentToday) {
            this.presentToday = presentToday;
        }

        public long getOnLeave() {
            return onLeave;
        }

        public void setOnLeave(long onLeave) {
            this.onLeave = onLeave;
        }

        public long getPendingRequests() {
            return pendingRequests;
        }

        public void setPendingRequests(long pendingRequests) {
            this.pendingRequests = pendingRequests;
        }
    }

    // ---------------------------------------------------------- Recruitment

    public static class Recruitment {
        private long openJobs;
        private long totalApplicants;
        private long interviewsScheduled;
        private long offersSent;
        private long hired;

        public Recruitment() {
        }

        public Recruitment(long openJobs, long totalApplicants, long interviewsScheduled,
                           long offersSent, long hired) {
            this.openJobs = openJobs;
            this.totalApplicants = totalApplicants;
            this.interviewsScheduled = interviewsScheduled;
            this.offersSent = offersSent;
            this.hired = hired;
        }

        public long getOpenJobs() {
            return openJobs;
        }

        public void setOpenJobs(long openJobs) {
            this.openJobs = openJobs;
        }

        public long getTotalApplicants() {
            return totalApplicants;
        }

        public void setTotalApplicants(long totalApplicants) {
            this.totalApplicants = totalApplicants;
        }

        public long getInterviewsScheduled() {
            return interviewsScheduled;
        }

        public void setInterviewsScheduled(long interviewsScheduled) {
            this.interviewsScheduled = interviewsScheduled;
        }

        public long getOffersSent() {
            return offersSent;
        }

        public void setOffersSent(long offersSent) {
            this.offersSent = offersSent;
        }

        public long getHired() {
            return hired;
        }

        public void setHired(long hired) {
            this.hired = hired;
        }
    }

    // ------------------------------------------------------- Recent employee

    public static class RecentEmployee {
        private Long employeeId;
        private String fullName;
        private String departmentName;
        private String roleTitle;
        private String status;
        private LocalDate joiningDate;

        public RecentEmployee() {
        }

        public RecentEmployee(Long employeeId, String fullName, String departmentName,
                              String roleTitle, String status, LocalDate joiningDate) {
            this.employeeId = employeeId;
            this.fullName = fullName;
            this.departmentName = departmentName;
            this.roleTitle = roleTitle;
            this.status = status;
            this.joiningDate = joiningDate;
        }

        public Long getEmployeeId() {
            return employeeId;
        }

        public void setEmployeeId(Long employeeId) {
            this.employeeId = employeeId;
        }

        public String getFullName() {
            return fullName;
        }

        public void setFullName(String fullName) {
            this.fullName = fullName;
        }

        public String getDepartmentName() {
            return departmentName;
        }

        public void setDepartmentName(String departmentName) {
            this.departmentName = departmentName;
        }

        public String getRoleTitle() {
            return roleTitle;
        }

        public void setRoleTitle(String roleTitle) {
            this.roleTitle = roleTitle;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }

        public LocalDate getJoiningDate() {
            return joiningDate;
        }

        public void setJoiningDate(LocalDate joiningDate) {
            this.joiningDate = joiningDate;
        }
    }

    // -------------------------------------------------------- Pending leave

    public static class PendingLeave {
        private Long leaveId;
        private Long employeeId;
        private String employeeName;
        private String leaveType;
        private LocalDate fromDate;
        private LocalDate toDate;
        private String reason;
        private String status;

        public PendingLeave() {
        }

        public PendingLeave(Long leaveId, Long employeeId, String employeeName, String leaveType,
                            LocalDate fromDate, LocalDate toDate, String reason, String status) {
            this.leaveId = leaveId;
            this.employeeId = employeeId;
            this.employeeName = employeeName;
            this.leaveType = leaveType;
            this.fromDate = fromDate;
            this.toDate = toDate;
            this.reason = reason;
            this.status = status;
        }

        public Long getLeaveId() {
            return leaveId;
        }

        public void setLeaveId(Long leaveId) {
            this.leaveId = leaveId;
        }

        public Long getEmployeeId() {
            return employeeId;
        }

        public void setEmployeeId(Long employeeId) {
            this.employeeId = employeeId;
        }

        public String getEmployeeName() {
            return employeeName;
        }

        public void setEmployeeName(String employeeName) {
            this.employeeName = employeeName;
        }

        public String getLeaveType() {
            return leaveType;
        }

        public void setLeaveType(String leaveType) {
            this.leaveType = leaveType;
        }

        public LocalDate getFromDate() {
            return fromDate;
        }

        public void setFromDate(LocalDate fromDate) {
            this.fromDate = fromDate;
        }

        public LocalDate getToDate() {
            return toDate;
        }

        public void setToDate(LocalDate toDate) {
            this.toDate = toDate;
        }

        public String getReason() {
            return reason;
        }

        public void setReason(String reason) {
            this.reason = reason;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }
    }
}
