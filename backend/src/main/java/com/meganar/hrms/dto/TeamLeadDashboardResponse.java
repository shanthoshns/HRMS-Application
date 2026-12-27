package com.meganar.hrms.dto;

import java.util.List;

/** Manager Dashboard payload: the four stat cards plus the team list. */
public class TeamLeadDashboardResponse {

    private long totalTeam;
    private long presentToday;
    private long onLeaveToday;
    private long pendingLeaveRequests;
    private List<TeamMemberResponse> team;

    public TeamLeadDashboardResponse() {
    }

    public TeamLeadDashboardResponse(long totalTeam, long presentToday, long onLeaveToday,
                                     long pendingLeaveRequests, List<TeamMemberResponse> team) {
        this.totalTeam = totalTeam;
        this.presentToday = presentToday;
        this.onLeaveToday = onLeaveToday;
        this.pendingLeaveRequests = pendingLeaveRequests;
        this.team = team;
    }

    public long getTotalTeam() { return totalTeam; }
    public void setTotalTeam(long totalTeam) { this.totalTeam = totalTeam; }
    public long getPresentToday() { return presentToday; }
    public void setPresentToday(long presentToday) { this.presentToday = presentToday; }
    public long getOnLeaveToday() { return onLeaveToday; }
    public void setOnLeaveToday(long onLeaveToday) { this.onLeaveToday = onLeaveToday; }
    public long getPendingLeaveRequests() { return pendingLeaveRequests; }
    public void setPendingLeaveRequests(long pendingLeaveRequests) { this.pendingLeaveRequests = pendingLeaveRequests; }
    public List<TeamMemberResponse> getTeam() { return team; }
    public void setTeam(List<TeamMemberResponse> team) { this.team = team; }
}
