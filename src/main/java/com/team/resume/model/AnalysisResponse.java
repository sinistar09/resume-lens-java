package com.team.resume.model;

import java.util.List;

public record AnalysisResponse(
    String analysisId,
    AnalysisMode mode,
    List<AnalysisItem> items
) {}
