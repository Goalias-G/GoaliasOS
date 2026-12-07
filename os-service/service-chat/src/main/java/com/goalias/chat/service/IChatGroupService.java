package com.goalias.chat.service;

import com.goalias.chat.domain.ChatGroup;
import com.goalias.chat.domain.bo.ChatGroupBo;

import java.util.Collection;
import java.util.List;

/**
 * 会话分组Service接口
 *
 * @author Goalias
 */
public interface IChatGroupService {

    /**
     * 查询当前用户的会话分组列表
     */
    List<ChatGroup> queryList(Long userId);

    /**
     * 新增会话分组
     */
    Long insertByBo(ChatGroupBo bo);

    /**
     * 修改会话分组
     */
    Boolean updateByBo(ChatGroupBo bo);

    /**
     * 删除会话分组，并将组内会话置为未分组
     */
    Boolean deleteWithValidByIds(Collection<Long> ids);

}
