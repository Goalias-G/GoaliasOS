package com.goalias.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.goalias.system.domain.DailyTask;
import org.apache.ibatis.annotations.Mapper;

/**
 * 个人任务 Mapper
 *
 * @author Goalias
 */
@Mapper
public interface DailyTaskMapper extends BaseMapper<DailyTask> {
}
