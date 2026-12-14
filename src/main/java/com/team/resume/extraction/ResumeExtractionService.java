package com.team.resume.extraction;

import com.team.resume.common.AnalysisException;
import com.team.resume.model.ResumeBasics;

public interface ResumeExtractionService {
    ResumeBasics extract(String text) throws AnalysisException;
}
