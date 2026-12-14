package com.team.resume.batch;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.team.resume.model.*;
import org.springframework.stereotype.Component;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;

@Component
public record CsvExporter(ObjectMapper mapper) {
    public byte[] export(AnalysisResponse result) throws JsonProcessingException {
        var csv = new StringBuilder("\uFEFF");
        row(csv, "analysis_id", "row_no", "source", "mode", "status", "name", "education", "major",
                "skills_json", "project_names_json", "basics_evidence_json", "strengths_json", "gaps_json",
                "fit_suggestions_json", "error_code", "error_message");
        int number = 0;
        for (var item : result.items()) {
            var basics = item.basics();
            var review = item.hrReview();
            var error = item.error();
            row(csv, result.analysisId(), ++number, item.source(), result.mode(), item.status(),
                    basics == null ? "" : basics.name(), basics == null ? "" : basics.education(),
                    basics == null ? "" : basics.major(), json(basics == null ? null : basics.skills()),
                    json(basics == null ? null : basics.projectNames()), basics == null ? "" : json(basics.evidence()),
                    json(review == null ? null : review.strengths()), json(review == null ? null : review.gaps()),
                    json(review == null ? null : review.fitSuggestions()), error == null ? "" : error.code(),
                    error == null ? "" : error.message());
        }
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private String json(Object value) throws JsonProcessingException {
        return value == null ? "[]" : mapper.writeValueAsString(value);
    }

    private void row(StringBuilder csv, Object... cells) {
        csv.append(Arrays.stream(cells).map(String::valueOf)
                .map(value -> "\"" + value.replace("\"", "\"\"") + "\"")
                .collect(Collectors.joining(","))).append("\r\n");
    }
}
