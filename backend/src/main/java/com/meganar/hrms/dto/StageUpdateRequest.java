package com.meganar.hrms.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** Moves an applicant to a new pipeline stage. */
public class StageUpdateRequest {

    @NotNull(message = "Stage is required")
    @Pattern(regexp = "APPLIED|SCREENING|INTERVIEW|OFFER|HIRED|REJECTED",
             message = "Stage must be APPLIED, SCREENING, INTERVIEW, OFFER, HIRED or REJECTED")
    private String stage;

    public String getStage() {
        return stage;
    }

    public void setStage(String stage) {
        this.stage = stage;
    }
}
