package com.goalias.chat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.goalias.chat.domain.McpClientServer;
import org.apache.ibatis.annotations.Mapper;

/**
 * 外部 MCP Client Server Mapper
 *
 * @author Goalias
 */
@Mapper
public interface McpClientServerMapper extends BaseMapper<McpClientServer> {
}
