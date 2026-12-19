package com.team.resume.web;

import com.team.resume.common.AnalysisException;
import com.team.resume.common.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Set;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.WebUtils;

@RestController
@Profile("!demo")
@RequestMapping(value = "/api/device-key", headers = "X-Resume-Device=true")
public record DeviceKeyController(DeviceKeyStore store) {
    private static final String COOKIE = "resume_device";
    private static final Set<String> LOOPBACK = Set.of("127.0.0.1", "::1", "0:0:0:0:0:0:0:1");

    static String account(HttpServletRequest request) {
        if (!LOOPBACK.contains(request.getRemoteAddr()) ||
                !Set.of("localhost", "127.0.0.1", "[::1]").contains(request.getServerName()) ||
                !"same-origin".equals(request.getHeader("Sec-Fetch-Site"))) {
            throw new AnalysisException(ErrorCode.INVALID_REQUEST, "请从本机 localhost 页面操作系统密钥库");
        }
        var cookie = WebUtils.getCookie(request, COOKIE);
        if (cookie == null || !cookie.getValue().matches("[a-f0-9-]{36}")) return null;
        return cookie.getValue();
    }

    @GetMapping
    public ResponseEntity<Boolean> status(HttpServletRequest request) {
        return ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL, "no-store").body(account(request) != null);
    }

    @PutMapping
    public ResponseEntity<Void> save(HttpServletRequest request, @RequestHeader(HttpHeaders.AUTHORIZATION) String auth) {
        String id = account(request);
        if (!auth.matches("Bearer [!-~]{1,512}")) {
            throw new AnalysisException(ErrorCode.INVALID_REQUEST, "请检查 API Key 的格式");
        }
        if (id == null) id = UUID.randomUUID().toString();
        store.save(id, auth.substring(7));
        return cookieResponse(request, id);
    }

    @DeleteMapping
    public ResponseEntity<Void> clear(HttpServletRequest request) {
        String id = account(request);
        if (id != null) store.delete(id);
        return cookieResponse(request, "");
    }

    private ResponseEntity<Void> cookieResponse(HttpServletRequest request, String id) {
        var cookie = ResponseCookie.from(COOKIE, id).httpOnly(true).secure(request.isSecure())
                .sameSite("Strict").path("/api").maxAge(id.isEmpty() ? 0 : 365L * 86400).build();
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookie.toString()).build();
    }
}
