package com.team.resume.model;

import java.util.List;

public record HrReview(
    List<ReviewItem> strengths,
    List<ReviewItem> gaps,
    List<ReviewItem> fitSuggestions
) {}
