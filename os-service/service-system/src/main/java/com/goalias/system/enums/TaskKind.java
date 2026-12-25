package com.goalias.system.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Locale;

/**
 * 个人任务类型（可空表示无）
 *
 * @author Goalias
 */
@Getter
@AllArgsConstructor
public enum TaskKind {

    FIRST_TIME("first_time"),
    HABIT("habit");

    private final String code;

    /**
     * 空串或 null 表示「无」；无法识别返回 null 且视为非法时由调用方校验
     */
    public static TaskKind fromCode(String code) {
        if (code == null || code.isBlank()) {
            return null;
        }
        String normalized = code.trim().toLowerCase(Locale.ROOT);
        if ("none".equals(normalized) || "null".equals(normalized)) {
            return null;
        }
        for (TaskKind value : values()) {
            if (value.code.equals(normalized)) {
                return value;
            }
        }
        throw new IllegalArgumentException("未知任务类型: " + code);
    }

    public static boolean isValidOrBlank(String code) {
        if (code == null || code.isBlank()) {
            return true;
        }
        try {
            fromCode(code);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    public static String normalize(String code) {
        TaskKind kind = fromCode(code);
        return kind == null ? null : kind.code;
    }
}
