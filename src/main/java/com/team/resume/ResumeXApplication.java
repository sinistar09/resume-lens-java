package com.team.resume;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import com.team.resume.web.BrowserLauncher;

@SpringBootApplication
public class ResumeXApplication {
    public static void main(String[] args) {
        var context = SpringApplication.run(ResumeXApplication.class, args);
        if (context instanceof ServletWebServerApplicationContext web &&
                context.getEnvironment().getProperty("resume.open-browser", Boolean.class, true)) {
            BrowserLauncher.open(web.getWebServer().getPort());
        }
    }
}
