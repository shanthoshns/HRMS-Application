package com.meganar.hrms.dto;

/** Approve / reject payload — remarks are optional. */
public class RequestReviewRequest {

    private String remarks;

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }
}
