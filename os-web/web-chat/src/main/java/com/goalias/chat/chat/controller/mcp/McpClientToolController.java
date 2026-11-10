package com.goalias.chat.chat.controller.mcp;

import cn.hutool.core.util.ObjectUtil;
import com.goalias.chat.chat.mcp.McpClientRegistry;
import com.goalias.chat.domain.bo.McpClientToolBo;
import com.goalias.chat.domain.vo.McpClientToolVo;
import com.goalias.chat.service.IMcpClientToolService;
import com.goalias.common.core.domain.R;
import com.goalias.common.core.exception.ServiceException;
import com.goalias.common.web.core.BaseController;
import com.goalias.common.web.domain.PageQuery;
import com.goalias.common.web.domain.TableDataInfo;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 外部 MCP Client 工具预览与启停
 *
 * @author Goalias
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/chat/mcp/tool")
public class McpClientToolController extends BaseController {

    private final IMcpClientToolService mcpClientToolService;
    private final McpClientRegistry mcpClientRegistry;

    /**
     * 工具列表（预览，来自 DB 缓存）
     */
    @GetMapping("/list")
    public TableDataInfo<McpClientToolVo> list(McpClientToolBo bo, PageQuery pageQuery) {
        return mcpClientToolService.queryPageList(bo, pageQuery);
    }

    /**
     * 工具详情
     */
    @GetMapping("/{id}")
    public R<McpClientToolVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long id) {
        return R.ok(mcpClientToolService.queryById(id));
    }

    /**
     * 自定义启停单个工具
     */
    @PutMapping("/changeStatus")
    public R<Void> changeStatus(@RequestBody McpClientToolBo bo) {
        if (ObjectUtil.isNull(bo.getId()) || ObjectUtil.isEmpty(bo.getStatus())) {
            throw new ServiceException("工具 ID 与状态不能为空");
        }
        boolean ok = mcpClientToolService.changeStatus(bo.getId(), bo.getStatus());
        if (!ok) {
            return toAjax(false);
        }
        mcpClientRegistry.refreshToolRuntime(bo.getId());
        return R.ok();
    }
}
