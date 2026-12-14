package com.team.resume.llm;

import java.util.List;
import com.team.resume.model.ResumeBasics;
import com.team.resume.model.ReviewItem;

public interface EvidenceValidator {
    ResumeBasics validateBasics(String text, ResumeBasics basics);
    List<ReviewItem> validateItems(String text, List<ReviewItem> items);
}
