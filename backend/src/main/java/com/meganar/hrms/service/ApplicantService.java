package com.meganar.hrms.service;

import com.meganar.hrms.dto.ApplicantResponse;
import com.meganar.hrms.dto.InterviewRequest;
import com.meganar.hrms.dto.InterviewResponse;
import com.meganar.hrms.entity.Applicant;
import com.meganar.hrms.entity.Interview;
import com.meganar.hrms.exception.ResourceNotFoundException;
import com.meganar.hrms.repository.ApplicantRepository;
import com.meganar.hrms.repository.InterviewRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ApplicantService {

    /** Fixed pipeline column order — every stage always appears, even when empty. */
    private static final List<Applicant.Stage> PIPELINE_ORDER = List.of(
            Applicant.Stage.APPLIED,
            Applicant.Stage.SCREENING,
            Applicant.Stage.INTERVIEW,
            Applicant.Stage.OFFER,
            Applicant.Stage.HIRED,
            Applicant.Stage.REJECTED);

    private final ApplicantRepository applicantRepository;
    private final InterviewRepository interviewRepository;
    private final NotificationService notificationService;

    public ApplicantService(ApplicantRepository applicantRepository,
                            InterviewRepository interviewRepository,
                            NotificationService notificationService) {
        this.applicantRepository = applicantRepository;
        this.interviewRepository = interviewRepository;
        this.notificationService = notificationService;
    }

    /** Flat list for the Applicants tab. */
    @Transactional(readOnly = true)
    public List<ApplicantResponse> getAll() {
        return applicantRepository.findAllForBoard().stream().map(this::toResponse).toList();
    }

    /**
     * Applicants grouped by stage for the Pipeline board. The map is ordered and always
     * contains every stage key, so the frontend renders a stable set of columns.
     */
    @Transactional(readOnly = true)
    public Map<String, List<ApplicantResponse>> getPipeline() {
        Map<String, List<ApplicantResponse>> board = new LinkedHashMap<>();
        for (Applicant.Stage stage : PIPELINE_ORDER) {
            board.put(stage.name(), new java.util.ArrayList<>());
        }
        for (Applicant a : applicantRepository.findAllForBoard()) {
            board.get(a.getStage().name()).add(toResponse(a));
        }
        return board;
    }

    /** Move an applicant to a new stage (drives the pipeline column they appear in). */
    @Transactional
    public ApplicantResponse changeStage(Long applicantId, String stageRaw) {
        Applicant applicant = findApplicantOrThrow(applicantId);
        Applicant.Stage previous = applicant.getStage();
        Applicant.Stage next = parseStage(stageRaw);
        applicant.setStage(next);
        Applicant saved = applicantRepository.save(applicant);

        if (previous != next) {
            notifyStageChange(saved, next);
        }
        return toResponse(saved);
    }

    /**
     * Schedule an interview and advance the applicant to the INTERVIEW stage
     * (unless they're already further along, in which case the stage is left alone).
     */
    @Transactional
    public InterviewResponse scheduleInterview(Long applicantId, InterviewRequest request) {
        Applicant applicant = findApplicantOrThrow(applicantId);

        Interview interview = new Interview();
        interview.setApplicant(applicant);
        interview.setInterviewDate(request.getInterviewDate());
        interview.setInterviewTime(request.getInterviewTime());
        interview.setInterviewType(request.getInterviewType());
        interview.setInterviewer(request.getInterviewer());
        interview.setNotes(request.getNotes());
        Interview saved = interviewRepository.save(interview);

        if (isBefore(applicant.getStage(), Applicant.Stage.INTERVIEW)) {
            applicant.setStage(Applicant.Stage.INTERVIEW);
            applicantRepository.save(applicant);
        }

        notificationService.createSystem(
                "Interview Scheduled",
                applicant.getName() + " — interview on " + request.getInterviewDate()
                        + (request.getInterviewTime() != null ? " at " + request.getInterviewTime() : ""));

        return toInterviewResponse(saved);
    }

    /** Emits the right notification for each pipeline transition (Step 9). */
    private void notifyStageChange(Applicant a, Applicant.Stage stage) {
        switch (stage) {
            case INTERVIEW -> notificationService.createSystem(
                    "Candidate Moved to Interview", a.getName() + " advanced to Interview");
            case OFFER -> notificationService.createSystem(
                    "Offer Sent", "Offer extended to " + a.getName());
            case HIRED -> notificationService.createSystem(
                    "Candidate Hired", a.getName() + " has been hired");
            default -> { /* APPLIED, SCREENING, REJECTED: no dedicated notification */ }
        }
    }

    @Transactional(readOnly = true)
    public List<InterviewResponse> getInterviews(Long applicantId) {
        findApplicantOrThrow(applicantId);
        return interviewRepository
                .findByApplicant_ApplicantIdOrderByInterviewDateDescInterviewTimeDesc(applicantId)
                .stream().map(this::toInterviewResponse).toList();
    }

    // ------------------------------------------------------------- internals

    private Applicant findApplicantOrThrow(Long id) {
        return applicantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Applicant not found with id: " + id));
    }

    private Applicant.Stage parseStage(String raw) {
        try {
            return Applicant.Stage.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw new ResourceNotFoundException("Unknown stage: " + raw);
        }
    }

    /** Ordinal comparison against PIPELINE_ORDER so scheduling never pulls someone backwards. */
    private boolean isBefore(Applicant.Stage current, Applicant.Stage target) {
        return PIPELINE_ORDER.indexOf(current) < PIPELINE_ORDER.indexOf(target);
    }

    private ApplicantResponse toResponse(Applicant a) {
        ApplicantResponse dto = new ApplicantResponse();
        dto.setApplicantId(a.getApplicantId());
        dto.setName(a.getName());
        dto.setEmail(a.getEmail());
        dto.setPhone(a.getPhone());
        dto.setJobId(a.getJob() != null ? a.getJob().getJobId() : null);
        dto.setPosition(a.getJob() != null ? a.getJob().getTitle() : null);
        dto.setStage(a.getStage().name());
        dto.setAppliedDate(a.getAppliedDate());
        dto.setHasResume(a.getResumePath() != null && !a.getResumePath().isBlank());
        dto.setInterviewCount(
                interviewRepository.findByApplicant_ApplicantIdOrderByInterviewDateDescInterviewTimeDesc(
                        a.getApplicantId()).size());
        return dto;
    }

    private InterviewResponse toInterviewResponse(Interview i) {
        InterviewResponse dto = new InterviewResponse();
        dto.setInterviewId(i.getInterviewId());
        dto.setApplicantId(i.getApplicant().getApplicantId());
        dto.setApplicantName(i.getApplicant().getName());
        dto.setInterviewDate(i.getInterviewDate());
        dto.setInterviewTime(i.getInterviewTime());
        dto.setInterviewType(i.getInterviewType());
        dto.setInterviewer(i.getInterviewer());
        dto.setNotes(i.getNotes());
        return dto;
    }
}
