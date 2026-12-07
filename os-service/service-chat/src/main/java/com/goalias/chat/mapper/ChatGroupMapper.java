package com.goalias.chat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.goalias.chat.domain.ChatGroup;
import org.apache.ibatis.annotations.Mapper;

/**
 * 会话分组Mapper接口
 *
 * @author Goalias
 */
@Mapper
public interface ChatGroupMapper extends BaseMapper<ChatGroup> {

}
