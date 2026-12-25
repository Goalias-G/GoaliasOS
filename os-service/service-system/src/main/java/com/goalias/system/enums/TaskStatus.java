package com.goalias.system.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Locale;
import java.util.Set;

/**
 * 个人任务状态
 *
 * @author Goalias
 */
@Getter
@AllArgsConstructor
public enum TaskStatus {

    PENDING("pending"),
    DOING("doing"),
    DONE("done"),
    CANCELLED("cancelled"),
    DELAYED("delayed");

    private final String code;

    public static final Set<String> ACTIVE_CODES = Set.of(PENDING.code, DOING.code, DELAYED.code);

    public static TaskStatus fromCode(String code) {
        if (code == null || code.isBlank()) {
            return null;
        }
        String normalized = code.trim().toLowerCase(Locale.ROOT);
        for (TaskStatus value : values()) {
            if (value.code.equals(normalized)) {
                return value;
            }
        }
        return null;
    }

    public static boolean isValid(String code) {
        return fromCode(code) != null;
    }
}
