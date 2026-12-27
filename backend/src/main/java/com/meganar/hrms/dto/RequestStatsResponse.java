package com.meganar.hrms.dto;

/** Aggregate counts for the four stat cards. */
public class RequestStatsResponse {

    private long total;
    private long inReview;
    private long approved;
    private long rejected;

    public RequestStatsResponse() {
    }

    public RequestStatsResponse(long total, long inReview, long approved, long rejected) {
        this.total = total;
        this.inReview = inReview;
        this.approved = approved;
        this.rejected = rejected;
    }

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }

    public long getInReview() {
        return inReview;
    }

    public void setInReview(long inReview) {
        this.inReview = inReview;
    }

    public long getApproved() {
        return approved;
    }

    public void setApproved(long approved) {
        this.approved = approved;
    }

    public long getRejected() {
        return rejected;
    }

    public void setRejected(long rejected) {
        this.rejected = rejected;
    }
}
