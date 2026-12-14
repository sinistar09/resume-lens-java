package com.team.resume.web;

import org.springframework.core.env.Environment;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public record HomeController(Environment environment) {
    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("demo", environment.matchesProfiles("demo"));
        return "index";
    }
}
