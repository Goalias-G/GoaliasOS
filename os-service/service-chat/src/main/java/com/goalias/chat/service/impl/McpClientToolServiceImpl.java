package com.goalias.chat.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goalias.chat.constant.McpClientConstants;
import com.goalias.chat.domain.McpClientTool;
import com.goalias.chat.domain.bo.McpClientToolBo;
import com.goalias.chat.domain.vo.McpClientToolVo;
import com.goalias.chat.mapper.McpClientToolMapper;
import com.goalias.chat.service.IMcpClientToolService;
import com.goalias.common.core.exception.ServiceException;
import com.goalias.common.core.utils.MapstructUtils;
import com.goalias.common.core.utils.StringUtils;
import com.goalias.common.web.domain.PageQuery;
import com.goalias.common.web.domain.TableDataInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;

/**
 * 外部 MCP Client 工具 Service 实现
 *
 * @author Goalias
 */
@RequiredArgsConstructor
@Service
public class McpClientToolServiceImpl implements IMcpClientToolService {

    private final McpClientToolMapper baseMapper;

    @Override
    public McpClientToolVo queryById(Long id) {
        return MapstructUtils.convert(baseMapper.selectById(id), McpClientToolVo.class);
    }

    @Override
    public McpClientTool getById(Long id) {
        return baseMapper.selectById(id);
    }

    @Override
    public TableDataInfo<McpClientToolVo> queryPageList(McpClientToolBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<McpClientTool> lqw = buildQueryWrapper(bo);
        lqw.orderByAsc(McpClientTool::getExposedName);
        Page<McpClientTool> page = baseMapper.selectPage(pageQuery.build(), lqw);
        Page<McpClientToolVo> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(MapstructUtils.convert(page.getRecords(), McpClientToolVo.class));
        return TableDataInfo.build(voPage);
    }

    @Override
    public List<McpClientTool> listByServerId(Long serverId) {
        if (serverId == null) {
            return Collections.emptyList();
        }
        return baseMapper.selectList(Wrappers.<McpClientTool>lambdaQuery()
            .eq(McpClientTool::getServerId, serverId)
            .orderByAsc(McpClientTool::getExposedName));
    }

    @Override
    public List<McpClientTool> listEnabledByServerId(Long serverId) {
        if (serverId == null) {
            return Collections.emptyList();
        }
        return baseMapper.selectList(Wrappers.<McpClientTool>lambdaQuery()
            .eq(McpClientTool::getServerId, serverId)
            .eq(McpClientTool::getStatus, McpClientConstants.STATUS_ENABLED)
            .orderByAsc(McpClientTool::getExposedName));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean changeStatus(Long id, String status) {
        McpClientTool tool = baseMapper.selectById(id);
        if (tool == null) {
            throw new ServiceException("MCP 工具不存在");
        }
        if (!McpClientConstants.STATUS_DISABLED.equals(status)
            && !McpClientConstants.STATUS_ENABLED.equals(status)) {
            throw new ServiceException("状态值非法");
        }
        McpClientTool update = new McpClientTool();
        update.setId(id);
        update.setStatus(status);
        return baseMapper.updateById(update) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteByServerIds(List<Long> serverIds) {
        if (serverIds == null || serverIds.isEmpty()) {
            return false;
        }
        return baseMapper.delete(Wrappers.<McpClientTool>lambdaQuery()
            .in(McpClientTool::getServerId, serverIds)) > 0;
    }

    private LambdaQueryWrapper<McpClientTool> buildQueryWrapper(McpClientToolBo bo) {
        LambdaQueryWrapper<McpClientTool> lqw = Wrappers.lambdaQuery();
        if (bo == null) {
            return lqw;
        }
        lqw.eq(bo.getServerId() != null, McpClientTool::getServerId, bo.getServerId());
        lqw.like(StringUtils.isNotBlank(bo.getExposedName()), McpClientTool::getExposedName, bo.getExposedName());
        lqw.like(StringUtils.isNotBlank(bo.getRemoteToolName()), McpClientTool::getRemoteToolName, bo.getRemoteToolName());
        lqw.eq(StringUtils.isNotBlank(bo.getStatus()), McpClientTool::getStatus, bo.getStatus());
        return lqw;
    }
}
