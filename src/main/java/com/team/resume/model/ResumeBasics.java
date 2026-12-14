package com.team.resume.model;

import java.util.List;
import java.util.Map;

public record ResumeBasics(
    String name,
    String education,
    String major,
    List<String> skills,
    List<String> projectNames,
    Map<String, List<String>> evidence
) {}
