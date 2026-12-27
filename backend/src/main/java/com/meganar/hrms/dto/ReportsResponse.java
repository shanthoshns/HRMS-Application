package com.meganar.hrms.dto;

import java.math.BigDecimal;
import java.util.List;

/** Everything the Reports & Analytics screen derives from employee/attendance data. */
public class ReportsResponse {

    private long totalHeadcount;
    private long presentToday;
    private long absentToday;
    private long totalAttendanceRecords;

    private BigDecimal totalGross;
    private BigDecimal totalNet;
    private long payrollEmployeeCount;

    private List<NamedCount> departmentHeadcount;
    private List<NamedCount> monthlyAttendanceTrend;

    public ReportsResponse() {
    }

    public long getTotalHeadcount() {
        return totalHeadcount;
    }

    public void setTotalHeadcount(long totalHeadcount) {
        this.totalHeadcount = totalHeadcount;
    }

    public long getPresentToday() {
        return presentToday;
    }

    public void setPresentToday(long presentToday) {
        this.presentToday = presentToday;
    }

    public long getAbsentToday() {
        return absentToday;
    }

    public void setAbsentToday(long absentToday) {
        this.absentToday = absentToday;
    }

    public long getTotalAttendanceRecords() {
        return totalAttendanceRecords;
    }

    public void setTotalAttendanceRecords(long totalAttendanceRecords) {
        this.totalAttendanceRecords = totalAttendanceRecords;
    }

    public BigDecimal getTotalGross() {
        return totalGross;
    }

    public void setTotalGross(BigDecimal totalGross) {
        this.totalGross = totalGross;
    }

    public BigDecimal getTotalNet() {
        return totalNet;
    }

    public void setTotalNet(BigDecimal totalNet) {
        this.totalNet = totalNet;
    }

    public long getPayrollEmployeeCount() {
        return payrollEmployeeCount;
    }

    public void setPayrollEmployeeCount(long payrollEmployeeCount) {
        this.payrollEmployeeCount = payrollEmployeeCount;
    }

    public List<NamedCount> getDepartmentHeadcount() {
        return departmentHeadcount;
    }

    public void setDepartmentHeadcount(List<NamedCount> departmentHeadcount) {
        this.departmentHeadcount = departmentHeadcount;
    }

    public List<NamedCount> getMonthlyAttendanceTrend() {
        return monthlyAttendanceTrend;
    }

    public void setMonthlyAttendanceTrend(List<NamedCount> monthlyAttendanceTrend) {
        this.monthlyAttendanceTrend = monthlyAttendanceTrend;
    }

    /** Simple label/value pair used by both charts. */
    public static class NamedCount {
        private String label;
        private long value;

        public NamedCount() {
        }

        public NamedCount(String label, long value) {
            this.label = label;
            this.value = value;
        }

        public String getLabel() {
            return label;
        }

        public void setLabel(String label) {
            this.label = label;
        }

        public long getValue() {
            return value;
        }

        public void setValue(long value) {
            this.value = value;
        }
    }
}
