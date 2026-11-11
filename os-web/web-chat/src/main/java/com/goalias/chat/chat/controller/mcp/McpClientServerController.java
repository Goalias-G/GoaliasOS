package com.goalias.chat.chat.controller.mcp;

import cn.hutool.core.util.ObjectUtil;
import com.goalias.chat.chat.mcp.McpClientRegistry;
import com.goalias.chat.constant.McpClientConstants;
import com.goalias.chat.domain.McpClientServer;
import com.goalias.chat.domain.bo.McpClientServerBo;
import com.goalias.chat.domain.vo.McpClientServerVo;
import com.goalias.chat.domain.vo.McpClientToolVo;
import com.goalias.chat.service.IMcpClientServerService;
import com.goalias.common.core.domain.R;
import com.goalias.common.core.exception.ServiceException;
import com.goalias.common.core.validate.AddGroup;
import com.goalias.common.core.validate.EditGroup;
import com.goalias.common.web.annotation.RepeatSubmit;
import com.goalias.common.web.core.BaseController;
import com.goalias.common.web.domain.PageQuery;
import com.goalias.common.web.domain.TableDataInfo;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 外部 MCP Client Server 配置
 *
 * @author Goalias
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/chat/mcp/server")
public class McpClientServerController extends BaseController {

    private final IMcpClientServerService mcpClientServerService;
    private final McpClientRegistry mcpClientRegistry;

    /**
     * 分页查询
     */
    @GetMapping("/list")
    public TableDataInfo<McpClientServerVo> list(McpClientServerBo bo, PageQuery pageQuery) {
        return mcpClientServerService.queryPageList(bo, pageQuery);
    }

    /**
     * 详情
     */
    @GetMapping("/{id}")
    public R<McpClientServerVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long id) {
        return R.ok(mcpClientServerService.queryById(id));
    }

    /**
     * 新增
     */
    @RepeatSubmit
    @PostMapping
    public R<Void> add(@Validated(AddGroup.class) @RequestBody McpClientServerBo bo) {
        boolean ok = mcpClientServerService.insertByBo(bo);
        if (ok && McpClientConstants.STATUS_ENABLED.equals(bo.getStatus()) && bo.getId() != null) {
            mcpClientRegistry.enableServer(bo.getId());
        }
        return toAjax(ok);
    }

    /**
     * 修改
     */
    @RepeatSubmit
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody McpClientServerBo bo) {
        McpClientServer before = mcpClientServerService.getById(bo.getId());
        if (before == null) {
            throw new ServiceException("MCP Server 不存在");
        }
        boolean ok = mcpClientServerService.updateByBo(bo);
        if (!ok) {
            return toAjax(false);
        }
        McpClientServer after = mcpClientServerService.getById(bo.getId());
        refreshRuntimeAfterUpdate(before, after);
        return R.ok();
    }

    /**
     * 启停
     */
    @PutMapping("/changeStatus")
    public R<Void> changeStatus(@RequestBody McpClientServerBo bo) {
        if (ObjectUtil.isNull(bo.getId()) || ObjectUtil.isEmpty(bo.getStatus())) {
            throw new ServiceException("Server ID 与状态不能为空");
        }
        boolean ok = mcpClientServerService.changeStatus(bo.getId(), bo.getStatus());
        if (!ok) {
            return toAjax(false);
        }
        if (McpClientConstants.STATUS_ENABLED.equals(bo.getStatus())) {
            mcpClientRegistry.enableServer(bo.getId());
        } else {
            mcpClientRegistry.disableServer(bo.getId());
        }
        return R.ok();
    }

    /**
     * 同步远端 tools（落库 + 刷新运行时）
     */
    @PostMapping("/{id}/syncTools")
    public R<Map<String, Object>> syncTools(@NotNull(message = "主键不能为空") @PathVariable Long id) {
        int count = mcpClientRegistry.syncTools(id);
        return R.ok(Map.of("toolCount", count));
    }

    /**
     * 连通性探测（不落库）
     */
    @PostMapping("/{id}/test")
    public R<List<McpClientToolVo>> test(@NotNull(message = "主键不能为空") @PathVariable Long id) {
        return R.ok(mcpClientRegistry.testConnection(id));
    }

    /**
     * 删除
     */
    @DeleteMapping("/{ids}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] ids) {
        for (Long id : ids) {
            mcpClientRegistry.removeServer(id);
        }
        return toAjax(mcpClientServerService.deleteWithValidByIds(List.of(ids)));
    }

    private void refreshRuntimeAfterUpdate(McpClientServer before, McpClientServer after) {
        if (after == null) {
            return;
        }
        boolean wasEnabled = McpClientConstants.STATUS_ENABLED.equals(before.getStatus());
        boolean nowEnabled = McpClientConstants.STATUS_ENABLED.equals(after.getStatus());
        boolean endpointChanged = !ObjectUtil.equal(before.getEndpointUrl(), after.getEndpointUrl())
            || !ObjectUtil.equal(before.getApiKey(), after.getApiKey())
            || !ObjectUtil.equal(before.getHeadersJson(), after.getHeadersJson())
            || !ObjectUtil.equal(before.getServerCode(), after.getServerCode())
            || !ObjectUtil.equal(before.getProtocolVersion(), after.getProtocolVersion())
            || !ObjectUtil.equal(before.getConnectTimeoutMs(), after.getConnectTimeoutMs())
            || !ObjectUtil.equal(before.getRequestTimeoutMs(), after.getRequestTimeoutMs());

        if (!nowEnabled) {
            mcpClientRegistry.disableServer(after.getId());
            return;
        }
        if (!wasEnabled || endpointChanged) {
            mcpClientRegistry.disableServer(after.getId());
            mcpClientRegistry.enableServer(after.getId());
        }
    }
}
