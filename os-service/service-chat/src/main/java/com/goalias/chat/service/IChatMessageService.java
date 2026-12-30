package com.goalias.chat.service;



import com.goalias.chat.domain.ChatMessage;
import com.goalias.chat.domain.bo.ChatMessageBo;
import com.goalias.common.web.domain.PageQuery;
import com.goalias.common.web.domain.TableDataInfo;

import java.util.Collection;
import java.util.List;

/**
 * 聊天消息Service接口
 *
 * @author Goalias
 * @since 2026-01-22 */
public interface IChatMessageService {

    /**
     * 查询聊天消息
     */
    ChatMessage queryById(Long id);

    /**
     * 查询聊天消息列表
     */
    TableDataInfo<ChatMessage> queryPageList(ChatMessageBo bo, PageQuery pageQuery);

    /**
     * 查询聊天消息列表
     */
    List<ChatMessage> queryList(ChatMessageBo bo);

    /**
     * 新增聊天消息
     */
    Boolean insertByBo(ChatMessageBo bo);

    /**
     * 修改聊天消息
     */
    Boolean updateByBo(ChatMessageBo bo);

    /**
     * 校验并批量删除聊天消息信息
     */
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);

    /**
     * 按会话取最近若干条消息（正序，用于组模型上下文）
     */
    List<ChatMessage> listRecentBySessionId(Long sessionId, int limit);

    /**
     * 已完成轮次数（以 assistant 消息条数近似）
     */
    long countCompletedRounds(Long sessionId);

    /**
     * 取增量摘要区间：id &gt; afterMsgId 且 id &lt; beforeMsgId，正序
     */
    List<ChatMessage> listBetweenMsgIds(Long sessionId, Long afterMsgId, Long beforeMsgId);

    /**
     * 取 id &gt; afterMsgId 的全部消息（正序）。afterMsgId 为空或 &lt;=0 时返回会话全部消息。
     */
    List<ChatMessage> listAfterMsgId(Long sessionId, Long afterMsgId);
}
