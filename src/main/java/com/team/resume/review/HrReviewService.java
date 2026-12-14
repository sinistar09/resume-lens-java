package com.team.resume.review;

import com.team.resume.common.AnalysisException;
import com.team.resume.model.ResumeBasics;
import com.team.resume.model.HrReview;

public interface HrReviewService {
    HrReview review(String text, ResumeBasics basics, String jobDescription) throws AnalysisException;
}
