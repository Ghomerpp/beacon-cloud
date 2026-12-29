package com.dianshang.service.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * 密码散列工具：SHA-256 十六进制
 */
public final class PasswordUtil {

    private PasswordUtil() {
    }

    public static String hash(String raw) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(raw.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("密码散列失败", e);
        }
    }
}
