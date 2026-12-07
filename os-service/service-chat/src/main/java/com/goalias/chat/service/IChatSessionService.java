package com.goalias.chat.service;

import com.goalias.chat.domain.ChatSession;
import com.goalias.chat.domain.bo.ChatSessionBo;
import com.goalias.common.web.domain.PageQuery;
import com.goalias.common.web.domain.TableDataInfo;

import java.util.Collection;
import java.util.List;

/**
 * 会话管理Service接口
 *
 * @author Goalias
 * @since 2026-01-22 */
public interface IChatSessionService {

    /**
     * 查询会话管理
     */
    ChatSession queryById(Long id);

    /**
     * 查询会话管理列表
     */
    TableDataInfo<ChatSession> queryPageList(ChatSessionBo bo, PageQuery pageQuery);

    /**
     * 查询会话管理列表
     */
    List<ChatSession> queryList(ChatSessionBo bo);

    /**
     * 新增会话管理
     */
    Boolean insertByBo(ChatSessionBo bo);

    /**
     * 修改会话管理
     */
    Boolean updateByBo(ChatSessionBo bo);

    /**
     * 更新当前用户会话的归档状态
     *
     * @param id 会话 ID
     * @param archiveStatus 归档状态（0：正常，1：已归档）
     * @return 是否成功
     */
    Boolean updateArchiveStatus(Long id, Integer archiveStatus);

    /**
     * 更新当前用户会话所属分组（groupId 为空表示移出分组）
     *
     * @param id 会话 ID
     * @param groupId 分组 ID，可为 null
     * @return 是否成功
     */
    Boolean updateGroupId(Long id, Long groupId);

    /**
     * 校验并批量删除会话管理信息
     */
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
}
