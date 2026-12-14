package com.team.resume.common;

public class AnalysisException extends RuntimeException {
    private final ErrorCode code;

    public AnalysisException(ErrorCode code, String message) {
        this(code, message, null);
    }

    public AnalysisException(ErrorCode code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
    }

    public ErrorCode code() { return code; }
}
