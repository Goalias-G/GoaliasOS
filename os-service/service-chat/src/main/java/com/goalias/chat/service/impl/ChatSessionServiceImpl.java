package com.goalias.chat.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goalias.chat.domain.ChatGroup;
import com.goalias.chat.domain.ChatMessage;
import com.goalias.chat.domain.ChatSession;
import com.goalias.chat.domain.bo.ChatSessionBo;
import com.goalias.chat.mapper.ChatGroupMapper;
import com.goalias.chat.mapper.ChatMessageMapper;
import com.goalias.chat.mapper.ChatSessionMapper;
import com.goalias.chat.service.IChatSessionService;
import com.goalias.common.core.exception.ServiceException;
import com.goalias.common.redis.constant.CacheNames;
import com.goalias.common.redis.service.RedisService;
import com.goalias.common.satoken.utils.LoginHelper;
import com.goalias.common.web.domain.PageQuery;
import com.goalias.common.web.domain.TableDataInfo;
import lombok.RequiredArgsConstructor;
import com.goalias.common.core.utils.MapstructUtils;
import com.goalias.common.core.utils.StringUtils;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 会话管理Service业务层处理
 *
 * @author Goalias
 * @since 2026-01-22
 */
@RequiredArgsConstructor
@Service
public class ChatSessionServiceImpl implements IChatSessionService {

    private final ChatSessionMapper baseMapper;
    private final ChatMessageMapper messageMapper;
    private final ChatGroupMapper chatGroupMapper;
    private final RedisService redisService;

    /**
     * 查询会话管理
     */
    @Override
    public ChatSession queryById(Long id) {
        return baseMapper.selectById(id);
    }

    /**
     * 查询会话管理列表
     * <p>
     * 默认按「分组内最近会话时间」让分组靠前，同分组内按会话时间倒序。
     */
    @Override
    public TableDataInfo<ChatSession> queryPageList(ChatSessionBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<ChatSession> lqw = buildQueryWrapper(bo);
        boolean customOrder = StringUtils.isNotBlank(pageQuery.getOrderByColumn());
        if (customOrder) {
            Page<ChatSession> result = baseMapper.selectPage(pageQuery.build(), lqw);
            return TableDataInfo.build(result);
        }

        // 无显式排序时：先查全量匹配记录，再按分组最近活跃时间排序后手工分页
        List<ChatSession> all = baseMapper.selectList(lqw);
        sortSessionsByGroupActivity(all);

        long pageNum = pageQuery.getPageNum() == null || pageQuery.getPageNum() <= 0
            ? PageQuery.DEFAULT_PAGE_NUM
            : pageQuery.getPageNum();
        long pageSize = pageQuery.getPageSize() == null
            ? PageQuery.DEFAULT_PAGE_SIZE
            : pageQuery.getPageSize();
        if (pageSize <= 0) {
            pageSize = PageQuery.DEFAULT_PAGE_SIZE;
        }

        long total = all.size();
        long fromIndex = Math.min((pageNum - 1) * pageSize, total);
        long toIndex = Math.min(fromIndex + pageSize, total);
        List<ChatSession> pageRecords = all.subList((int) fromIndex, (int) toIndex);

        Page<ChatSession> page = new Page<>(pageNum, pageSize, total);
        page.setRecords(pageRecords);
        return TableDataInfo.build(page);
    }

    /**
     * 查询会话管理列表
     */
    @Override
    public List<ChatSession> queryList(ChatSessionBo bo) {
        LambdaQueryWrapper<ChatSession> lqw = buildQueryWrapper(bo);
        List<ChatSession> list = baseMapper.selectList(lqw);
        sortSessionsByGroupActivity(list);
        return list;
    }

    private LambdaQueryWrapper<ChatSession> buildQueryWrapper(ChatSessionBo bo) {
        LambdaQueryWrapper<ChatSession> lqw = Wrappers.lambdaQuery();
        lqw.eq(bo.getUserId() != null, ChatSession::getUserId, bo.getUserId());
        lqw.eq(StringUtils.isNotBlank(bo.getSessionTitle()), ChatSession::getSessionTitle, bo.getSessionTitle());
        lqw.eq(StringUtils.isNotBlank(bo.getSessionContent()), ChatSession::getSessionContent, bo.getSessionContent());
        lqw.eq(bo.getArchiveStatus() != null, ChatSession::getArchiveStatus, bo.getArchiveStatus());
        lqw.eq(bo.getGroupId() != null, ChatSession::getGroupId, bo.getGroupId());
        return lqw;
    }

    /**
     * 分组按组内最近会话时间倒序；同组内按会话时间倒序。未分组视为独立分组。
     */
    private void sortSessionsByGroupActivity(List<ChatSession> sessions) {
        if (sessions == null || sessions.isEmpty()) {
            return;
        }
        Map<Long, Long> groupLatest = sessions.stream()
            .collect(Collectors.groupingBy(
                session -> session.getGroupId() == null ? Long.MIN_VALUE : session.getGroupId(),
                Collectors.mapping(this::sessionActivityTime, Collectors.maxBy(Long::compareTo))
            ))
            .entrySet()
            .stream()
            .collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue().orElse(0L)));

        sessions.sort(Comparator
            .comparingLong((ChatSession s) -> groupLatest.getOrDefault(
                s.getGroupId() == null ? Long.MIN_VALUE : s.getGroupId(), 0L))
            .reversed()
            .thenComparing(Comparator.comparingLong(this::sessionActivityTime).reversed()));
    }

    private long sessionActivityTime(ChatSession session) {
        Date time = session.getUpdateTime() != null ? session.getUpdateTime() : session.getCreateTime();
        return time == null ? 0L : time.getTime();
    }

    /**
     * 新增会话管理
     */
    @Override
    public Boolean insertByBo(ChatSessionBo bo) {
        ChatSession add = MapstructUtils.convert(bo, ChatSession.class);
        validEntityBeforeSave(add);
        boolean flag = baseMapper.insert(add) > 0;
        if (flag) {
            bo.setId(add.getId());
        }
        return flag;
    }

    /**
     * 修改会话管理
     */
    @Override
    public Boolean updateByBo(ChatSessionBo bo) {
        ChatSession update = MapstructUtils.convert(bo, ChatSession.class);
        validEntityBeforeSave(update);
        return baseMapper.updateById(update) > 0;
    }

    /**
     * 更新当前用户会话的归档状态，避免跨用户修改会话。
     */
    @Override
    public Boolean updateArchiveStatus(Long id, Integer archiveStatus) {
        ChatSession update = new ChatSession();
        update.setArchiveStatus(archiveStatus);
        return baseMapper.update(update, Wrappers.<ChatSession>lambdaUpdate()
            .eq(ChatSession::getId, id)
            .eq(ChatSession::getUserId, LoginHelper.getUserId())) > 0;
    }

    /**
     * 更新当前用户会话所属分组；groupId 为空时移至未分组。
     */
    @Override
    public Boolean updateGroupId(Long id, Long groupId) {
        Long userId = LoginHelper.getUserId();
        ChatSession session = baseMapper.selectOne(Wrappers.<ChatSession>lambdaQuery()
            .eq(ChatSession::getId, id)
            .eq(ChatSession::getUserId, userId));
        if (session == null) {
            throw new ServiceException("会话不存在");
        }
        if (groupId != null) {
            ChatGroup group = chatGroupMapper.selectOne(Wrappers.<ChatGroup>lambdaQuery()
                .eq(ChatGroup::getId, groupId)
                .eq(ChatGroup::getUserId, userId));
            if (group == null) {
                throw new ServiceException("分组不存在");
            }
        }
        return baseMapper.update(null, Wrappers.<ChatSession>lambdaUpdate()
            .set(ChatSession::getGroupId, groupId)
            .eq(ChatSession::getId, id)
            .eq(ChatSession::getUserId, userId)) > 0;
    }

    /**
     * 保存前的数据校验
     */
    private void validEntityBeforeSave(ChatSession entity) {
        //TODO 做一些数据校验,如唯一约束
    }

    /**
     * 批量删除会话管理
     */
    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        if (isValid) {
            //TODO 做一些业务上的校验,判断是否需要校验
        }
        boolean isSuccess = baseMapper.deleteBatchIds(ids) > 0;
        if (isSuccess) {
            LambdaQueryWrapper<ChatMessage> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(ChatMessage::getUserId, LoginHelper.getUserId());
            queryWrapper.in(ChatMessage::getSessionId, ids);
            messageMapper.delete(queryWrapper);
            for (Long id : ids) {
                if (id == null) {
                    continue;
                }
                redisService.del(CacheNames.CHAT_SESSION_SUMMARY + id);
                redisService.del(CacheNames.CHAT_SESSION_SUMMARY_LOCK + id);
            }
        }
        return isSuccess;
    }
}
