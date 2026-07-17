package com.guilin.tourism.util;

import com.guilin.tourism.exception.BusinessException;

import java.util.regex.Pattern;

public final class InputSanitizer {
    private static final Pattern DANGEROUS = Pattern.compile(
            "(?is)<\\s*(script|iframe|object|embed|style|link|meta)|javascript\\s*:|on[a-z]+\\s*=");

    private InputSanitizer() {}

    public static String plainText(String value, String field, int maxLength) {
        if (value == null) return null;
        String normalized = value.replaceAll("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F]", "").trim();
        if (normalized.length() > maxLength)
            throw new BusinessException(400, field + "长度不能超过" + maxLength + "个字符");
        if (DANGEROUS.matcher(normalized).find())
            throw new BusinessException(400, field + "包含不安全内容");
        return normalized.replaceAll("<[^>]+>", "");
    }

    public static String richText(String value, String field, int maxLength) {
        if (value == null) return null;
        String normalized = value.replaceAll("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F]", "").trim();
        if (normalized.length() > maxLength)
            throw new BusinessException(400, field + "长度不能超过" + maxLength + "个字符");
        if (DANGEROUS.matcher(normalized).find())
            throw new BusinessException(400, field + "包含不安全内容");
        return normalized;
    }
}
