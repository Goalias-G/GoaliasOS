package com.goalias.mcp.tools;

import com.goalias.mcp.tools.support.JsonSchemas;
import com.goalias.mcp.tools.support.McpResults;
import com.goalias.mcp.tools.support.McpToolConstants;
import com.goalias.system.domain.DailyTask;
import com.goalias.system.service.IMcpBusinessService;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 个人任务 MCP 只读工具
 *
 * @author Goalias
 */
@Component
@RequiredArgsConstructor
public class TaskQueryTool implements McpToolContributor {

    private final IMcpBusinessService businessService;

    @Override
    public List<McpServerFeatures.SyncToolSpecification> toolSpecifications() {
        return List.of(McpServerFeatures.SyncToolSpecification.builder()
                .tool(McpSchema.Tool.builder()
                        .name("get_tasks")
                        .description("查询个人任务列表（只读）。支持周期 day/week/month/year、状态、最近天数或起止日期，默认最近7天未限制状态、最多20条。")
                        .inputSchema(JsonSchemas.object(Map.of(
                                "periodType", JsonSchemas.property("string", "周期：day/week/month/year（可选）"),
                                "status", JsonSchemas.property("string", "状态：pending/doing/done/cancelled/delayed（可选）"),
                                "days", JsonSchemas.property("integer", "按截止日回溯最近多少天，与 startDate/endDate 二选一，默认7", 7),
                                "startDate", JsonSchemas.property("string", "截止日起 yyyy-MM-dd（可选）"),
                                "endDate", JsonSchemas.property("string", "截止日止 yyyy-MM-dd（可选）"),
                                "limit", JsonSchemas.property("integer", "返回条数上限，最大50", 20)
                        )))
                        .build())
                .callHandler((exchange, request) -> McpResults.call(() -> getTasks(request.arguments())))
                .build());
    }

    private List<Map<String, Object>> getTasks(Map<String, Object> arguments) {
        int limit = Math.min(Math.max(1, McpResults.getInt(arguments, "limit", 20)), 50);
        String periodType = McpResults.getString(arguments, "periodType", null);
        String status = McpResults.getString(arguments, "status", null);

        LocalDate endDate;
        LocalDate beginDate;
        String startStr = McpResults.getString(arguments, "startDate", null);
        String endStr = McpResults.getString(arguments, "endDate", null);
        if (startStr != null || endStr != null) {
            endDate = endStr != null ? LocalDate.parse(endStr) : LocalDate.now();
            beginDate = startStr != null ? LocalDate.parse(startStr) : endDate.minusDays(6);
        } else {
            int days = Math.max(1, McpResults.getInt(arguments, "days", 7));
            endDate = LocalDate.now();
            beginDate = endDate.minusDays(days - 1L);
        }

        List<DailyTask> tasks = businessService.queryTasks(
                McpToolConstants.DEFAULT_USER_ID, periodType, status, beginDate, endDate, limit);

        List<Map<String, Object>> result = new ArrayList<>();
        for (DailyTask task : tasks) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", task.getId());
            item.put("title", task.getTitle());
            item.put("content", task.getContent());
            item.put("periodType", task.getPeriodType());
            item.put("dueDate", task.getDueDate() != null ? task.getDueDate().toString() : null);
            item.put("status", task.getStatus());
            item.put("taskType", task.getTaskType());
            result.add(item);
        }
        return result;
    }
}
