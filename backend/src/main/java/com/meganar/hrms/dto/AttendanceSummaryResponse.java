package com.meganar.hrms.dto;

import java.time.LocalDate;

/** Aggregated attendance history for one employee (or the whole company) over a period. */
public class AttendanceSummaryResponse {

    private Long employeeId;
    private String employeeName;
    private LocalDate fromDate;
    private LocalDate toDate;

    private long presentDays;
    private long absentDays;
    private long halfDays;
    private long onLeaveDays;
    private long totalRecords;

    private long totalWorkedMinutes;
    private String totalWorkedHours;
    private String averageWorkedHours;

    /** Present + half days, as a percentage of records in the period. */
    private int attendancePercentage;

    public AttendanceSummaryResponse() {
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

    public long getPresentDays() {
        return presentDays;
    }

    public void setPresentDays(long presentDays) {
        this.presentDays = presentDays;
    }

    public long getAbsentDays() {
        return absentDays;
    }

    public void setAbsentDays(long absentDays) {
        this.absentDays = absentDays;
    }

    public long getHalfDays() {
        return halfDays;
    }

    public void setHalfDays(long halfDays) {
        this.halfDays = halfDays;
    }

    public long getOnLeaveDays() {
        return onLeaveDays;
    }

    public void setOnLeaveDays(long onLeaveDays) {
        this.onLeaveDays = onLeaveDays;
    }

    public long getTotalRecords() {
        return totalRecords;
    }

    public void setTotalRecords(long totalRecords) {
        this.totalRecords = totalRecords;
    }

    public long getTotalWorkedMinutes() {
        return totalWorkedMinutes;
    }

    public void setTotalWorkedMinutes(long totalWorkedMinutes) {
        this.totalWorkedMinutes = totalWorkedMinutes;
    }

    public String getTotalWorkedHours() {
        return totalWorkedHours;
    }

    public void setTotalWorkedHours(String totalWorkedHours) {
        this.totalWorkedHours = totalWorkedHours;
    }

    public String getAverageWorkedHours() {
        return averageWorkedHours;
    }

    public void setAverageWorkedHours(String averageWorkedHours) {
        this.averageWorkedHours = averageWorkedHours;
    }

    public int getAttendancePercentage() {
        return attendancePercentage;
    }

    public void setAttendancePercentage(int attendancePercentage) {
        this.attendancePercentage = attendancePercentage;
    }
}
