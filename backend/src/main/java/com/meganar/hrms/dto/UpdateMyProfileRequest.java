package com.meganar.hrms.dto;

import jakarta.validation.constraints.Size;

/**
 * Fields an employee may edit on their own profile. Deliberately excludes salary,
 * department, role title, status and manager — those stay HR/Admin-only via
 * {@code PUT /api/employees/{id}}.
 */
public class UpdateMyProfileRequest {

    @Size(max = 20, message = "Phone number is too long")
    private String phone;

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
}
