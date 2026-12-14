package com.team.resume.analysis;

import com.team.resume.extraction.ResumeExtractionService;
import com.team.resume.model.*;
import com.team.resume.review.HrReviewService;
import org.springframework.context.annotation.*;
import java.util.*;

@Configuration
@Profile("demo")
public class DemoConfig {
    @Bean
    @Primary
    ResumeExtractionService sampleExtraction() {
        return text -> new ResumeBasics("林晓（固定样例）", "【未提及】", "软件工程", List.of("Java"), List.of(),
                Map.of("name", List.of(), "education", List.of(), "major", List.of(), "skills", List.of(), "projectNames", List.of()));
    }

    @Bean
    @Primary
    HrReviewService sampleReview() {
        return (text, basics, job) -> new HrReview(List.of(new ReviewItem("固定样例：具备 Java 技能", List.of())),
                List.of(new ReviewItem("未说明项目成果", List.of())),
                List.of(new ReviewItem(job == null ? "补充求职方向" : "按岗位要求补充项目经历", List.of())));
    }
}
