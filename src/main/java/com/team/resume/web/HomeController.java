package com.team.resume.web;

import org.springframework.core.env.Environment;
import com.team.resume.llm.LlmProperties;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public record HomeController(Environment environment, LlmProperties properties) {
    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("demo", environment.matchesProfiles("demo"));
        model.addAttribute("serverConfigured", !properties.resolvedApiKey().isEmpty());
        model.addAttribute("defaultModel", new LlmProperties().resolvedModel());
        return "index";
    }
}
