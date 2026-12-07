package com.goalias.chat.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.goalias.chat.domain.ChatGroup;
import com.goalias.chat.domain.ChatSession;
import com.goalias.chat.domain.bo.ChatGroupBo;
import com.goalias.chat.mapper.ChatGroupMapper;
import com.goalias.chat.mapper.ChatSessionMapper;
import com.goalias.chat.service.IChatGroupService;
import com.goalias.common.core.exception.ServiceException;
import com.goalias.common.core.utils.MapstructUtils;
import com.goalias.common.core.utils.StringUtils;
import com.goalias.common.satoken.utils.LoginHelper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;

/**
 * 会话分组Service业务层处理
 *
 * @author Goalias
 */
@RequiredArgsConstructor
@Service
public class ChatGroupServiceImpl implements IChatGroupService {

    private final ChatGroupMapper baseMapper;
    private final ChatSessionMapper chatSessionMapper;

    @Override
    public List<ChatGroup> queryList(Long userId) {
        return baseMapper.selectList(Wrappers.<ChatGroup>lambdaQuery()
            .eq(ChatGroup::getUserId, userId)
            .orderByAsc(ChatGroup::getCreateTime));
    }

    @Override
    public Long insertByBo(ChatGroupBo bo) {
        String name = StringUtils.trim(bo.getName());
        if (StringUtils.isBlank(name)) {
            throw new ServiceException("分组名称不能为空");
        }
        bo.setName(name);
        assertNameUnique(bo.getUserId(), name, null);

        ChatGroup add = MapstructUtils.convert(bo, ChatGroup.class);
        baseMapper.insert(add);
        return add.getId();
    }

    @Override
    public Boolean updateByBo(ChatGroupBo bo) {
        String name = StringUtils.trim(bo.getName());
        if (StringUtils.isBlank(name)) {
            throw new ServiceException("分组名称不能为空");
        }
        bo.setName(name);

        ChatGroup existing = baseMapper.selectOne(Wrappers.<ChatGroup>lambdaQuery()
            .eq(ChatGroup::getId, bo.getId())
            .eq(ChatGroup::getUserId, LoginHelper.getUserId()));
        if (existing == null) {
            throw new ServiceException("分组不存在");
        }
        assertNameUnique(existing.getUserId(), name, bo.getId());

        ChatGroup update = MapstructUtils.convert(bo, ChatGroup.class);
        update.setUserId(null);
        return baseMapper.updateById(update) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteWithValidByIds(Collection<Long> ids) {
        Long userId = LoginHelper.getUserId();
        Long owned = baseMapper.selectCount(Wrappers.<ChatGroup>lambdaQuery()
            .eq(ChatGroup::getUserId, userId)
            .in(ChatGroup::getId, ids));
        if (owned == null || owned != ids.size()) {
            throw new ServiceException("分组不存在或无权删除");
        }

        boolean removed = baseMapper.delete(Wrappers.<ChatGroup>lambdaQuery()
            .eq(ChatGroup::getUserId, userId)
            .in(ChatGroup::getId, ids)) > 0;
        if (removed) {
            chatSessionMapper.update(null, Wrappers.<ChatSession>lambdaUpdate()
                .set(ChatSession::getGroupId, null)
                .eq(ChatSession::getUserId, userId)
                .in(ChatSession::getGroupId, ids));
        }
        return removed;
    }

    private void assertNameUnique(Long userId, String name, Long excludeId) {
        LambdaQueryWrapper<ChatGroup> wrapper = Wrappers.<ChatGroup>lambdaQuery()
            .eq(ChatGroup::getUserId, userId)
            .eq(ChatGroup::getName, name);
        if (excludeId != null) {
            wrapper.ne(ChatGroup::getId, excludeId);
        }
        if (baseMapper.selectCount(wrapper) > 0) {
            throw new ServiceException("分组名称已存在");
        }
    }

}
