package com.team.resume.web;

import com.github.javakeyring.Keyring;
import com.team.resume.common.AnalysisException;
import com.team.resume.common.ErrorCode;
import org.springframework.stereotype.Component;

@Component
public class DeviceKeyStore {
    private static final String SERVICE = "Resume Lens - DeepSeek";

    public synchronized void save(String account, String key) {
        try (var keyring = Keyring.create()) {
            keyring.setPassword(SERVICE, account, key);
        } catch (Exception | LinkageError failure) {
            throw unavailable("保存");
        }
    }

    public synchronized String read(String account) {
        try (var keyring = Keyring.create()) {
            return keyring.getPassword(SERVICE, account);
        } catch (Exception | LinkageError failure) {
            throw unavailable("读取");
        }
    }

    public synchronized void delete(String account) {
        try (var keyring = Keyring.create()) {
            keyring.deletePassword(SERVICE, account);
        } catch (Exception | LinkageError failure) {
            throw unavailable("删除");
        }
    }

    private AnalysisException unavailable(String action) {
        return new AnalysisException(ErrorCode.MODEL_CALL_FAILED,
                "无法" + action + "密钥，请检查系统密钥库是否已安装并解锁。");
    }
}
