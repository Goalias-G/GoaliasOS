package com.goalias.chat.service;

import com.goalias.chat.domain.McpClientServer;
import com.goalias.chat.domain.bo.McpClientServerBo;
import com.goalias.chat.domain.dto.McpToolSyncItem;
import com.goalias.chat.domain.vo.McpClientServerVo;
import com.goalias.common.web.domain.PageQuery;
import com.goalias.common.web.domain.TableDataInfo;

import java.util.Collection;
import java.util.List;

/**
 * 外部 MCP Client Server Service
 *
 * @author Goalias
 */
public interface IMcpClientServerService {

    McpClientServerVo queryById(Long id);

    McpClientServer getById(Long id);

    TableDataInfo<McpClientServerVo> queryPageList(McpClientServerBo bo, PageQuery pageQuery);

    List<McpClientServerVo> queryList(McpClientServerBo bo);

    /**
     * 查询全部启用中的 Server
     */
    List<McpClientServer> listEnabledServers();

    Boolean insertByBo(McpClientServerBo bo);

    Boolean updateByBo(McpClientServerBo bo);

    Boolean changeStatus(Long id, String status);

    Boolean deleteWithValidByIds(Collection<Long> ids);

    /**
     * 按远端 listTools 结果 upsert 工具缓存，并更新同步时间
     *
     * @return 同步后的工具数量
     */
    int upsertToolsFromSync(Long serverId, List<McpToolSyncItem> tools);

    /**
     * 记录同步/连接错误
     */
    void markError(Long serverId, String errorMessage);

    /**
     * 清除错误并刷新同步时间
     */
    void markSyncSuccess(Long serverId);
}
