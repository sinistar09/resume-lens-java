package com.team.resume.web;

import java.io.IOException;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class BrowserLauncher {
    private static final Logger log = LoggerFactory.getLogger(BrowserLauncher.class);

    private BrowserLauncher() {}

    public static void open(int port) {
        String url = "http://localhost:" + port + "/";
        log.info("简历分析工作台：{}", url);
        String system = System.getProperty("os.name").toLowerCase(Locale.ROOT);
        ProcessBuilder launcher;
        if (system.startsWith("windows")) {
            launcher = new ProcessBuilder("rundll32.exe", "url.dll,FileProtocolHandler", url);
        } else if (system.startsWith("mac")) {
            launcher = new ProcessBuilder("open", url);
        } else {
            if (System.getenv("DISPLAY") == null && System.getenv("WAYLAND_DISPLAY") == null) return;
            launcher = new ProcessBuilder("xdg-open", url);
        }
        try {
            launcher.redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .redirectError(ProcessBuilder.Redirect.DISCARD).start().onExit().thenAccept(process -> {
                        if (process.exitValue() != 0) log.warn("请手动打开 {}", url);
                    });
        } catch (IOException | SecurityException failure) {
            log.warn("无法启动默认浏览器，请手动打开 {}", url);
        }
    }
}
