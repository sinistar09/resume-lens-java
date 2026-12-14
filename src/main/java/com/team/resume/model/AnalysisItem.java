package com.team.resume.model;

public record AnalysisItem(
    String source,
    AnalysisStatus status,
    ResumeBasics basics,
    HrReview hrReview,
    ErrorInfo error
) {}
