package com.goalias.schedule;

import com.goalias.common.core.utils.StringUtils;
import com.goalias.common.notification.core.MailTemplate;
import com.goalias.common.satoken.utils.LoginHelper;
import com.goalias.system.domain.DailyTask;
import com.goalias.system.domain.vo.SysUserVo;
import com.goalias.system.enums.TaskPeriodType;
import com.goalias.system.service.IDailyTaskService;
import com.goalias.system.service.ISysUserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 个人任务：自动延期 + 临期邮件提醒
 *
 * @author Goalias
 */
@Slf4j
@RequiredArgsConstructor
@Component
@Profile("prod")
public class DailyTaskSchedule {

    private static final DateTimeFormatter DATE_TIME_FORMATTER =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String TEMPLATE_PATH = "classpath:templates/taskRemindTemplate.html";

    /**
     * 提醒档位：相对 due_date 的天数差 → 位图 bit
     * day: T-1, T0；week: T-3, T-1；month: T-7, T-3, T-1；year: T-30, T-7, T-1
     */
    private static final Map<String, int[]> REMIND_OFFSETS = Map.of(
        TaskPeriodType.DAY.getCode(), new int[]{1, 0},
        TaskPeriodType.WEEK.getCode(), new int[]{3, 1},
        TaskPeriodType.MONTH.getCode(), new int[]{7, 3, 1},
        TaskPeriodType.YEAR.getCode(), new int[]{30, 7, 1}
    );

    private final IDailyTaskService dailyTaskService;
    private final ISysUserService userService;
    private final MailTemplate mailTemplate;
    private final ResourceLoader resourceLoader;

    /**
     * 每天 00:05：过期 pending/doing → delayed
     */
    @Scheduled(cron = "0 5 0 * * ?", zone = "Asia/Shanghai")
    public void autoMarkDelayed() {
        try {
            LocalDate today = LocalDate.now();
            int updated = dailyTaskService.markDelayedBefore(today);
            log.info("任务自动延期完成，影响 {} 条，日期 {}", updated, today);
        } catch (Exception e) {
            log.error("任务自动延期失败", e);
        }
    }

    /**
     * 每天 08:00：按周期多档临期提醒，按用户汇总一封邮件
     */
    @Scheduled(cron = "0 0 8 * * ?", zone = "Asia/Shanghai")
    public void remindApproachingTasks() {
        try {
            LocalDate today = LocalDate.now();
            LocalDate end = today.plusDays(30);
            List<DailyTask> candidates = dailyTaskService.listActiveDueBetween(today, end);
            if (candidates.isEmpty()) {
                log.info("任务临期提醒：无候选任务");
                return;
            }

            Map<Long, List<RemindItem>> byUser = new LinkedHashMap<>();
            for (DailyTask task : candidates) {
                RemindItem item = matchRemind(task, today);
                if (item == null) {
                    continue;
                }
                byUser.computeIfAbsent(task.getUserId(), k -> new ArrayList<>()).add(item);
            }

            String template = loadTemplate();
            String generatedAt = DATE_TIME_FORMATTER.format(LocalDateTime.now());
            int mailCount = 0;
            for (Map.Entry<Long, List<RemindItem>> entry : byUser.entrySet()) {
                // 仅超级管理员可接收邮件
                if (!LoginHelper.isSuperAdmin(entry.getKey())){
                    continue;
                }
                SysUserVo user = userService.selectUserById(entry.getKey());
                if (user == null || StringUtils.isBlank(user.getEmail())) {
                    continue;
                }
                List<RemindItem> items = entry.getValue();
                String rows = buildRows(items);
                String html = template
                    .replace("{{generatedAt}}", escapeHtml(generatedAt))
                    .replace("{{taskCount}}", String.valueOf(items.size()))
                    .replace("{{taskRows}}", rows);
                mailTemplate.sendHtmlMail(user.getEmail(),
                    "Goalias OS 任务临期提醒 · " + items.size() + " 项", html);
                for (RemindItem item : items) {
                    dailyTaskService.updateRemindInfo(item.task.getId(), item.newMask);
                }
                mailCount++;
            }
            log.info("任务临期提醒完成，发送 {} 封邮件", mailCount);
        } catch (Exception e) {
            log.error("任务临期提醒失败", e);
        }
    }

    private RemindItem matchRemind(DailyTask task, LocalDate today) {
        if (task.getDueDate() == null || task.getPeriodType() == null) {
            return null;
        }
        int[] offsets = REMIND_OFFSETS.get(task.getPeriodType());
        if (offsets == null) {
            return null;
        }
        long daysUntil = ChronoUnit.DAYS.between(today, task.getDueDate());
        int mask = task.getRemindMask() == null ? 0 : task.getRemindMask();
        for (int i = 0; i < offsets.length; i++) {
            if (daysUntil == offsets[i]) {
                int bit = 1 << i;
                if ((mask & bit) == 0) {
                    return new RemindItem(task, mask | bit, "T-" + offsets[i]);
                }
            }
        }
        return null;
    }

    private String buildRows(List<RemindItem> items) {
        StringBuilder sb = new StringBuilder();
        for (RemindItem item : items) {
            DailyTask t = item.task;
            sb.append("<tr>")
                .append("<td>").append(escapeHtml(t.getTitle())).append("</td>")
                .append("<td>").append(escapeHtml(periodLabel(t.getPeriodType()))).append("</td>")
                .append("<td>").append(t.getDueDate()).append("</td>")
                .append("<td>").append(escapeHtml(statusLabel(t.getStatus()))).append("</td>")
                .append("<td>").append(escapeHtml(typeLabel(t.getTaskType()))).append("</td>")
                .append("<td>").append(escapeHtml(item.stageLabel)).append("</td>")
                .append("</tr>");
        }
        return sb.toString();
    }

    private String loadTemplate() throws Exception {
        Resource resource = resourceLoader.getResource(TEMPLATE_PATH);
        try (InputStream inputStream = resource.getInputStream()) {
            return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static String periodLabel(String code) {
        return switch (StringUtils.blankToDefault(code, "")) {
            case "day" -> "日";
            case "week" -> "周";
            case "month" -> "月";
            case "year" -> "年";
            default -> code;
        };
    }

    private static String statusLabel(String code) {
        return switch (StringUtils.blankToDefault(code, "")) {
            case "pending" -> "待办";
            case "doing" -> "进行中";
            case "done" -> "完成";
            case "cancelled" -> "取消";
            case "delayed" -> "延期";
            default -> code;
        };
    }

    private static String typeLabel(String code) {
        if (StringUtils.isBlank(code)) {
            return "无";
        }
        return switch (code) {
            case "first_time" -> "第一次";
            case "habit" -> "培养习惯";
            default -> code;
        };
    }

    private static String escapeHtml(String value) {
        return Objects.requireNonNullElse(value, "")
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;");
    }

    private record RemindItem(DailyTask task, int newMask, String stageLabel) {
    }
}
