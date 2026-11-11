package com.goalias.chat.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goalias.chat.constant.McpClientConstants;
import com.goalias.chat.domain.McpClientServer;
import com.goalias.chat.domain.McpClientTool;
import com.goalias.chat.domain.bo.McpClientServerBo;
import com.goalias.chat.domain.dto.McpToolSyncItem;
import com.goalias.chat.domain.vo.McpClientServerVo;
import com.goalias.chat.mapper.McpClientServerMapper;
import com.goalias.chat.mapper.McpClientToolMapper;
import com.goalias.chat.service.IMcpClientServerService;
import com.goalias.common.core.exception.ServiceException;
import com.goalias.common.core.utils.MapstructUtils;
import com.goalias.common.core.utils.StringUtils;
import com.goalias.common.web.domain.PageQuery;
import com.goalias.common.web.domain.TableDataInfo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 外部 MCP Client Server Service 实现
 *
 * @author Goalias
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class McpClientServerServiceImpl implements IMcpClientServerService {

    private final McpClientServerMapper baseMapper;
    private final McpClientToolMapper toolMapper;

    @Override
    public McpClientServerVo queryById(Long id) {
        return MapstructUtils.convert(baseMapper.selectById(id), McpClientServerVo.class);
    }

    @Override
    public McpClientServer getById(Long id) {
        return baseMapper.selectById(id);
    }

    @Override
    public TableDataInfo<McpClientServerVo> queryPageList(McpClientServerBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<McpClientServer> lqw = buildQueryWrapper(bo);
        lqw.orderByDesc(McpClientServer::getCreateTime);
        Page<McpClientServer> page = baseMapper.selectPage(pageQuery.build(), lqw);
        Page<McpClientServerVo> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(MapstructUtils.convert(page.getRecords(), McpClientServerVo.class));
        return TableDataInfo.build(voPage);
    }

    @Override
    public List<McpClientServerVo> queryList(McpClientServerBo bo) {
        return MapstructUtils.convert(baseMapper.selectList(buildQueryWrapper(bo)), McpClientServerVo.class);
    }

    @Override
    public List<McpClientServer> listEnabledServers() {
        return baseMapper.selectList(Wrappers.<McpClientServer>lambdaQuery()
            .eq(McpClientServer::getStatus, McpClientConstants.STATUS_ENABLED)
            .orderByAsc(McpClientServer::getId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean insertByBo(McpClientServerBo bo) {
        McpClientServer entity = MapstructUtils.convert(bo, McpClientServer.class);
        prepareDefaults(entity);
        validateBeforeSave(entity, true);
        boolean ok = baseMapper.insert(entity) > 0;
        if (ok) {
            bo.setId(entity.getId());
        }
        return ok;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateByBo(McpClientServerBo bo) {
        McpClientServer exist = requireServer(bo.getId());
        McpClientServer entity = MapstructUtils.convert(bo, McpClientServer.class);
        if (StrUtil.isBlank(entity.getTransportType())) {
            entity.setTransportType(McpClientConstants.TRANSPORT_HTTP_STREAMABLE);
        }
        if (StrUtil.isBlank(entity.getProtocolVersion())) {
            entity.setProtocolVersion(StrUtil.blankToDefault(
                exist.getProtocolVersion(), McpClientConstants.DEFAULT_PROTOCOL_VERSION));
        }
        if (entity.getApiKey() != null && entity.getApiKey().contains("*")) {
            entity.setApiKey(exist.getApiKey());
        }
        validateBeforeSave(entity, false);
        return baseMapper.updateById(entity) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean changeStatus(Long id, String status) {
        requireServer(id);
        if (!McpClientConstants.STATUS_DISABLED.equals(status)
            && !McpClientConstants.STATUS_ENABLED.equals(status)) {
            throw new ServiceException("状态值非法");
        }
        McpClientServer update = new McpClientServer();
        update.setId(id);
        update.setStatus(status);
        return baseMapper.updateById(update) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteWithValidByIds(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return false;
        }
        toolMapper.delete(Wrappers.<McpClientTool>lambdaQuery().in(McpClientTool::getServerId, ids));
        return baseMapper.deleteBatchIds(ids) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int upsertToolsFromSync(Long serverId, List<McpToolSyncItem> tools) {
        McpClientServer server = requireServer(serverId);
        Map<String, McpClientTool> existMap = toolMapper.selectList(Wrappers.<McpClientTool>lambdaQuery()
                .eq(McpClientTool::getServerId, serverId))
            .stream()
            .collect(Collectors.toMap(McpClientTool::getRemoteToolName, Function.identity(), (a, b) -> a));

        Map<String, McpToolSyncItem> incoming = new HashMap<>();
        if (tools != null) {
            for (McpToolSyncItem item : tools) {
                if (item == null || StrUtil.isBlank(item.getRemoteToolName())) {
                    continue;
                }
                incoming.put(item.getRemoteToolName(), item);
            }
        }

        Date now = new Date();
        for (McpToolSyncItem item : incoming.values()) {
            String exposedName = StrUtil.blankToDefault(item.getExposedName(),
                server.getServerCode() + "_" + item.getRemoteToolName());
            McpClientTool exist = existMap.get(item.getRemoteToolName());
            if (exist == null) {
                McpClientTool created = new McpClientTool();
                created.setServerId(serverId);
                created.setRemoteToolName(item.getRemoteToolName());
                created.setExposedName(exposedName);
                created.setDescription(item.getDescription());
                created.setInputSchema(item.getInputSchema());
                created.setStatus(McpClientConstants.STATUS_ENABLED);
                toolMapper.insert(created);
            } else {
                McpClientTool update = new McpClientTool();
                update.setId(exist.getId());
                update.setExposedName(exposedName);
                update.setDescription(item.getDescription());
                update.setInputSchema(item.getInputSchema());
                toolMapper.updateById(update);
            }
        }

        // 远端已删除的工具做逻辑删除
        for (McpClientTool exist : existMap.values()) {
            if (!incoming.containsKey(exist.getRemoteToolName())) {
                toolMapper.deleteById(exist.getId());
            }
        }

        markSyncSuccess(serverId);
        return incoming.size();
    }

    @Override
    public void markError(Long serverId, String errorMessage) {
        if (serverId == null) {
            return;
        }
        String message = StrUtil.maxLength(StrUtil.blankToDefault(errorMessage, "unknown"), 1000);
        baseMapper.update(null, new LambdaUpdateWrapper<McpClientServer>()
            .eq(McpClientServer::getId, serverId)
            .set(McpClientServer::getLastError, message)
            .set(McpClientServer::getUpdateTime, new Date()));
    }

    @Override
    public void markSyncSuccess(Long serverId) {
        if (serverId == null) {
            return;
        }
        baseMapper.update(null, new LambdaUpdateWrapper<McpClientServer>()
            .eq(McpClientServer::getId, serverId)
            .set(McpClientServer::getLastSyncTime, new Date())
            .set(McpClientServer::getLastError, null)
            .set(McpClientServer::getUpdateTime, new Date()));
    }

    private LambdaQueryWrapper<McpClientServer> buildQueryWrapper(McpClientServerBo bo) {
        LambdaQueryWrapper<McpClientServer> lqw = Wrappers.lambdaQuery();
        if (bo == null) {
            return lqw;
        }
        lqw.like(StringUtils.isNotBlank(bo.getServerName()), McpClientServer::getServerName, bo.getServerName());
        lqw.eq(StringUtils.isNotBlank(bo.getServerCode()), McpClientServer::getServerCode, bo.getServerCode());
        lqw.eq(StringUtils.isNotBlank(bo.getStatus()), McpClientServer::getStatus, bo.getStatus());
        lqw.eq(StringUtils.isNotBlank(bo.getTransportType()), McpClientServer::getTransportType, bo.getTransportType());
        return lqw;
    }

    private void prepareDefaults(McpClientServer entity) {
        if (StrUtil.isBlank(entity.getTransportType())) {
            entity.setTransportType(McpClientConstants.TRANSPORT_HTTP_STREAMABLE);
        }
        if (StrUtil.isBlank(entity.getProtocolVersion())) {
            entity.setProtocolVersion(McpClientConstants.DEFAULT_PROTOCOL_VERSION);
        }
        if (StrUtil.isBlank(entity.getStatus())) {
            entity.setStatus(McpClientConstants.STATUS_DISABLED);
        }
        if (entity.getConnectTimeoutMs() == null) {
            entity.setConnectTimeoutMs(McpClientConstants.DEFAULT_CONNECT_TIMEOUT_MS);
        }
        if (entity.getRequestTimeoutMs() == null) {
            entity.setRequestTimeoutMs(McpClientConstants.DEFAULT_REQUEST_TIMEOUT_MS);
        }
    }

    private void validateBeforeSave(McpClientServer entity, boolean creating) {
        if (!McpClientConstants.TRANSPORT_HTTP_STREAMABLE.equals(entity.getTransportType())) {
            throw new ServiceException("仅支持 http_streamable 类型的 MCP Server");
        }
        if (StrUtil.isBlank(entity.getProtocolVersion())) {
            entity.setProtocolVersion(McpClientConstants.DEFAULT_PROTOCOL_VERSION);
        }
        if (!McpClientConstants.PROTOCOL_AUTO.equals(entity.getProtocolVersion())
            && !McpClientConstants.PROTOCOL_2025_11_25.equals(entity.getProtocolVersion())
            && !McpClientConstants.PROTOCOL_2026_07_28.equals(entity.getProtocolVersion())) {
            throw new ServiceException("protocolVersion 仅支持 auto、2025-11-25、2026-07-28");
        }
        if (StrUtil.isBlank(entity.getEndpointUrl())
            || !(entity.getEndpointUrl().startsWith("http://") || entity.getEndpointUrl().startsWith("https://"))) {
            throw new ServiceException("Endpoint 必须是 http/https URL");
        }
        Long excludeId = creating ? null : entity.getId();
        Long codeCount = baseMapper.selectCount(Wrappers.<McpClientServer>lambdaQuery()
            .eq(McpClientServer::getServerCode, entity.getServerCode())
            .ne(excludeId != null, McpClientServer::getId, excludeId));
        if (codeCount != null && codeCount > 0) {
            throw new ServiceException("Server 短码已存在: " + entity.getServerCode());
        }
        if (entity.getHeadersJson() != null && StrUtil.isNotBlank(entity.getHeadersJson())) {
            try {
                cn.hutool.json.JSONUtil.parseObj(entity.getHeadersJson());
            } catch (Exception e) {
                throw new ServiceException("headersJson 必须是合法 JSON 对象");
            }
        }
    }

    private McpClientServer requireServer(Long id) {
        McpClientServer server = baseMapper.selectById(id);
        if (server == null) {
            throw new ServiceException("MCP Server 不存在");
        }
        return server;
    }
}
