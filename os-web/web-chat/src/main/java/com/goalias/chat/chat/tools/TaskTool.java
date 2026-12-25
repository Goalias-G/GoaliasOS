package com.goalias.chat.chat.tools;

import com.goalias.chat.chat.support.TtlTokenContext;
import com.goalias.common.core.utils.StringUtils;
import com.goalias.system.domain.bo.DailyTaskBo;
import com.goalias.system.domain.vo.DailyTaskVo;
import com.goalias.system.enums.TaskStatus;
import com.goalias.system.service.IDailyTaskService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 个人任务 AI 工具：查询 / 创建更新 / 删除
 *
 * @author Goalias
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class TaskTool implements OsToolProvider {

    private final IDailyTaskService dailyTaskService;

    @OsTool(name = "query_tasks", description = "查询当前用户的个人任务。"
        + "修改或删除前应先调用本工具确认任务 id。默认返回未完成任务（pending/doing/delayed），最多 30 条。")
    public Map<String, Object> queryTasks(
        @OsToolParam(name = "periodType", description = "周期 day/week/month/year，可选") String periodType,
        @OsToolParam(name = "status", description = "状态，可选；不传则查 pending+doing+delayed") String status,
        @OsToolParam(name = "taskType", description = "类型 first_time/habit，可选") String taskType,
        @OsToolParam(name = "keyword", description = "标题/内容关键词，可选") String keyword,
        @OsToolParam(name = "beginDueDate", description = "截止日起 yyyy-MM-dd，可选") String beginDueDate,
        @OsToolParam(name = "endDueDate", description = "截止日止 yyyy-MM-dd，可选") String endDueDate) {

        Long userId = TtlTokenContext.getCurrentUserId();
        DailyTaskBo bo = new DailyTaskBo();
        bo.setUserId(userId);
        if (StringUtils.isNotBlank(periodType)) {
            bo.setPeriodType(periodType.trim());
        }
        if (StringUtils.isNotBlank(taskType)) {
            bo.setTaskType(taskType.trim());
        }
        if (StringUtils.isNotBlank(keyword)) {
            bo.setKeyword(keyword.trim());
        }
        if (StringUtils.isNotBlank(beginDueDate)) {
            bo.setBeginDueDate(LocalDate.parse(beginDueDate.trim()));
        }
        if (StringUtils.isNotBlank(endDueDate)) {
            bo.setEndDueDate(LocalDate.parse(endDueDate.trim()));
        }

        List<DailyTaskVo> list = dailyTaskService.queryList(bo);
        if (StringUtils.isBlank(status)) {
            list = list.stream()
                .filter(t -> TaskStatus.ACTIVE_CODES.contains(t.getStatus()))
                .collect(Collectors.toList());
        } else {
            String st = status.trim().toLowerCase();
            list = list.stream().filter(t -> st.equals(t.getStatus())).collect(Collectors.toList());
        }
        if (list.size() > 30) {
            list = list.subList(0, 30);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("count", list.size());
        result.put("tasks", list.stream().map(this::toBrief).collect(Collectors.toList()));
        return result;
    }

    @OsTool(name = "upsert_task", description = "创建或更新个人任务。"
        + "无 id 时创建；有 id 时更新（须先 query_tasks 确认）。"
        + "同一意图成功后禁止重复调用。")
    public Map<String, Object> upsertTask(
        @OsToolParam(name = "id", description = "任务 id，更新时必填") Long id,
        @OsToolParam(name = "title", description = "任务标题", required = true) String title,
        @OsToolParam(name = "content", description = "任务详情，可选") String content,
        @OsToolParam(name = "periodType", description = "周期 day/week/month/year", required = true) String periodType,
        @OsToolParam(name = "dueDate", description = "截止日期 yyyy-MM-dd，可空，默认取周期结束日") String dueDate,
        @OsToolParam(name = "anchorDate", description = "周期锚点 yyyy-MM-dd，可空，默认今天；用于下期任务") String anchorDate,
        @OsToolParam(name = "status", description = "状态，默认 pending") String status,
        @OsToolParam(name = "taskType", description = "类型 first_time/habit，可空") String taskType,
        @OsToolParam(name = "remark", description = "备注，可选") String remark) {

        Long userId = TtlTokenContext.getCurrentUserId();
        DailyTaskBo bo = new DailyTaskBo();
        bo.setUserId(userId);
        bo.setId(id);
        bo.setTitle(title);
        bo.setContent(content);
        bo.setPeriodType(periodType);
        if (StringUtils.isNotBlank(dueDate)) {
            bo.setDueDate(LocalDate.parse(dueDate.trim()));
        }
        if (StringUtils.isNotBlank(anchorDate)) {
            bo.setAnchorDate(LocalDate.parse(anchorDate.trim()));
        }
        bo.setStatus(StringUtils.isNotBlank(status) ? status : TaskStatus.PENDING.getCode());
        bo.setTaskType(taskType);
        bo.setRemark(remark);

        DailyTaskVo vo;
        if (id == null) {
            vo = dailyTaskService.insertByBo(bo);
        } else {
            vo = dailyTaskService.updateByBo(bo);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", true);
        result.put("action", id == null ? "created" : "updated");
        result.put("task", toBrief(vo));
        result.put("message", id == null ? "任务已创建" : "任务已更新");
        return result;
    }

    @OsTool(name = "delete_task", description = "删除个人任务。须用户明确表达删除意图，并先 query_tasks 确认 id。")
    public Map<String, Object> deleteTask(
        @OsToolParam(name = "id", description = "任务 id", required = true) Long id) {

        Long userId = TtlTokenContext.getCurrentUserId();
        boolean ok = Boolean.TRUE.equals(dailyTaskService.deleteByIdForUser(id, userId));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", ok);
        result.put("id", id);
        result.put("message", ok ? "任务已删除" : "删除失败");
        return result;
    }

    private Map<String, Object> toBrief(DailyTaskVo vo) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("id", vo.getId());
        item.put("title", vo.getTitle());
        item.put("content", vo.getContent());
        item.put("periodType", vo.getPeriodType());
        item.put("dueDate", vo.getDueDate() != null ? vo.getDueDate().toString() : null);
        item.put("periodStart", vo.getPeriodStart() != null ? vo.getPeriodStart().toString() : null);
        item.put("periodEnd", vo.getPeriodEnd() != null ? vo.getPeriodEnd().toString() : null);
        item.put("status", vo.getStatus());
        item.put("taskType", vo.getTaskType());
        item.put("overdue", vo.getOverdue());
        return item;
    }
}
