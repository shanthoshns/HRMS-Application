package com.meganar.hrms.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Bulk "Save Attendance" payload for one day. */
public class AttendanceMarkRequest {

    /** Defaults to today when omitted. */
    private LocalDate date;

    @NotEmpty(message = "At least one attendance entry is required")
    @Valid
    private List<Entry> entries;

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public List<Entry> getEntries() {
        return entries;
    }

    public void setEntries(List<Entry> entries) {
        this.entries = entries;
    }

    public static class Entry {

        @NotNull(message = "Employee is required")
        private Long employeeId;

        @NotNull(message = "Status is required")
        @Pattern(regexp = "PRESENT|ABSENT|HALF_DAY|ON_LEAVE",
                 message = "Status must be PRESENT, ABSENT, HALF_DAY or ON_LEAVE")
        private String status;

        private LocalTime checkIn;
        private LocalTime checkOut;

        public Long getEmployeeId() {
            return employeeId;
        }

        public void setEmployeeId(Long employeeId) {
            this.employeeId = employeeId;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }

        public LocalTime getCheckIn() {
            return checkIn;
        }

        public void setCheckIn(LocalTime checkIn) {
            this.checkIn = checkIn;
        }

        public LocalTime getCheckOut() {
            return checkOut;
        }

        public void setCheckOut(LocalTime checkOut) {
            this.checkOut = checkOut;
        }
    }
}
