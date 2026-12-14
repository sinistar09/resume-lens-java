package com.team.resume.web;

import com.team.resume.analysis.*;
import com.team.resume.batch.CsvExporter;
import com.team.resume.model.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.util.*;

@RestController
@RequestMapping("/api/resume-analyses")
public record AnalysisController(AnalysisService service, AnalysisResultStore store, CsvExporter exporter) {
    public record Request(AnalysisMode mode, String text, String jobDescription) {}

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public AnalysisResponse paste(@RequestBody Request request) {
        return service.paste(request.mode(), request.text(), request.jobDescription());
    }

    @PostMapping(path = "/batch", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public AnalysisResponse batch(@RequestParam AnalysisMode mode, @RequestParam List<MultipartFile> files,
                                  @RequestParam(required = false) String jobDescription) {
        var uploads = files.stream().map(file -> new AnalysisService.Upload(
                Objects.toString(file.getOriginalFilename(), "").replace('\\', '/').replaceFirst("^.*/", ""), file)).toList();
        return service.batch(mode, uploads, jobDescription);
    }

    @GetMapping("/{analysisId}/export")
    public ResponseEntity<byte[]> export(@PathVariable String analysisId) throws IOException {
        var result = store.get(analysisId);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"resume-analyses-" + result.analysisId() + ".csv\"")
                .body(exporter.export(result));
    }
}
