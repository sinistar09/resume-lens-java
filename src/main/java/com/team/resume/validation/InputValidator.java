package com.team.resume.validation;

import com.team.resume.common.AnalysisException;
import com.team.resume.model.AnalysisMode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import static com.team.resume.common.ErrorCode.*;

@Component
public class InputValidator {
    @Value("${resume.max-text-chars}") private int maxText;
    @Value("${resume.max-jd-chars}") private int maxJob;
    @Value("${resume.max-files}") private int maxFiles;
    @Value("${resume.max-file-bytes}") private int maxBytes;

    public String job(AnalysisMode mode, String job) {
        if (mode == null) throw new AnalysisException(INVALID_REQUEST, "缺少模式");
        if (mode == AnalysisMode.BASIC || job == null || job.isBlank()) return null;
        if (job.length() > maxJob) throw new AnalysisException(INPUT_TOO_LONG, "岗位描述过长");
        return job.strip();
    }

    public void count(int count) {
        if (count < 1 || count > maxFiles) throw new AnalysisException(INVALID_REQUEST, "请上传 1 至 " + maxFiles + " 份文件");
    }

    public String text(String text, boolean pasted) {
        if (text == null) throw new AnalysisException(INVALID_REQUEST, "缺少 text");
        if (text.startsWith("\uFEFF")) text = text.substring(1);
        if (text.length() > maxText) throw new AnalysisException(INPUT_TOO_LONG, "简历过长");
        long count = text.codePoints().filter(point -> !Character.isWhitespace(point) && !Character.isSpaceChar(point)).count();
        if (count == 0) throw new AnalysisException(EMPTY_TEXT, "简历内容为空");
        if (pasted && count < 10) throw new AnalysisException(EMPTY_TEXT, "粘贴内容至少需要 10 个非空白字符");
        return text;
    }

    public String file(String name, org.springframework.core.io.InputStreamSource source) {
        if (!name.toLowerCase(Locale.ROOT).endsWith(".txt")) throw new AnalysisException(INVALID_FILE_TYPE, "只支持 TXT 文件");
        try (InputStream stream = source.getInputStream()) {
            byte[] bytes = stream.readNBytes(maxBytes + 1);
            if (bytes.length > maxBytes) throw new AnalysisException(REQUEST_TOO_LARGE, "文件过大");
            return text(StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString(), false);
        } catch (CharacterCodingException exception) {
            throw new AnalysisException(INVALID_ENCODING, "文件不是有效的 UTF-8", exception);
        } catch (IOException exception) {
            throw new AnalysisException(FILE_READ_ERROR, "读取文件失败", exception);
        }
    }
}
