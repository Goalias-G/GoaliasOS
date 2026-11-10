package com.goalias.chat.service;

import com.goalias.chat.domain.McpClientTool;
import com.goalias.chat.domain.bo.McpClientToolBo;
import com.goalias.chat.domain.vo.McpClientToolVo;
import com.goalias.common.web.domain.PageQuery;
import com.goalias.common.web.domain.TableDataInfo;

import java.util.List;

/**
 * 外部 MCP Client 工具 Service
 *
 * @author Goalias
 */
public interface IMcpClientToolService {

    McpClientToolVo queryById(Long id);

    McpClientTool getById(Long id);

    TableDataInfo<McpClientToolVo> queryPageList(McpClientToolBo bo, PageQuery pageQuery);

    List<McpClientTool> listByServerId(Long serverId);

    /**
     * 查询指定 Server 下已启用的工具
     */
    List<McpClientTool> listEnabledByServerId(Long serverId);

    Boolean changeStatus(Long id, String status);

    /**
     * 逻辑删除某 Server 下全部工具
     */
    Boolean deleteByServerIds(List<Long> serverIds);
}
