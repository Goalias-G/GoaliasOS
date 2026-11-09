package com.goalias.system.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goalias.common.core.exception.ServiceException;
import com.goalias.common.core.utils.StringUtils;
import com.goalias.common.satoken.utils.LoginHelper;
import com.goalias.system.domain.DailyCalendarNote;
import com.goalias.system.domain.bo.DailyCalendarNoteBo;
import com.goalias.system.domain.vo.CalendarDayTaskVo;
import com.goalias.system.domain.vo.DailyCalendarNoteVo;
import com.goalias.system.mapper.DailyCalendarNoteMapper;
import com.goalias.system.service.IDailyCalendarNoteService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 日历日笔记 Service 实现
 *
 * @author Goalias
 */
@Service
public class DailyCalendarNoteServiceImpl extends ServiceImpl<DailyCalendarNoteMapper, DailyCalendarNote>
    implements IDailyCalendarNoteService {

    private static final Set<String> TASK_STATUS = Set.of("pending", "done", "cancelled");

    @Override
    public List<DailyCalendarNoteVo> listByMonth(YearMonth month) {
        if (month == null) {
            throw new ServiceException("月份不能为空");
        }
        Long userId = LoginHelper.getUserId();
        LocalDate start = month.atDay(1);
        LocalDate end = month.atEndOfMonth();
        LambdaQueryWrapper<DailyCalendarNote> lqw = Wrappers.lambdaQuery();
        lqw.eq(DailyCalendarNote::getUserId, userId)
            .ge(DailyCalendarNote::getNoteDate, start)
            .le(DailyCalendarNote::getNoteDate, end)
            .orderByAsc(DailyCalendarNote::getNoteDate);
        return baseMapper.selectList(lqw).stream().map(this::toVo).collect(Collectors.toList());
    }

    @Override
    public DailyCalendarNoteVo getByDate(LocalDate date) {
        if (date == null) {
            throw new ServiceException("日期不能为空");
        }
        DailyCalendarNote entity = findByUserAndDate(LoginHelper.getUserId(), date);
        return entity == null ? null : toVo(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DailyCalendarNoteVo saveByDate(DailyCalendarNoteBo bo) {
        if (bo == null || bo.getNoteDate() == null) {
            throw new ServiceException("日期不能为空");
        }
        validateTasks(bo.getTasks());

        Long userId = LoginHelper.getUserId();
        DailyCalendarNote existing = findByUserAndDate(userId, bo.getNoteDate());
        DailyCalendarNote entity = existing != null ? existing : new DailyCalendarNote();
        entity.setUserId(userId);
        entity.setNoteDate(bo.getNoteDate());
        entity.setMoodEmoji(StringUtils.trim(bo.getMoodEmoji()));
        entity.setNote(StringUtils.trim(bo.getNote()));
        entity.setTasksJson(serializeTasks(bo.getTasks()));

        if (existing == null) {
            baseMapper.insert(entity);
        } else {
            baseMapper.updateById(entity);
        }
        return toVo(entity);
    }

    private DailyCalendarNote findByUserAndDate(Long userId, LocalDate date) {
        return baseMapper.selectOne(Wrappers.<DailyCalendarNote>lambdaQuery()
            .eq(DailyCalendarNote::getUserId, userId)
            .eq(DailyCalendarNote::getNoteDate, date)
            .last("LIMIT 1"));
    }

    private void validateTasks(List<CalendarDayTaskVo> tasks) {
        if (CollUtil.isEmpty(tasks)) {
            return;
        }
        if (tasks.size() > 20) {
            throw new ServiceException("单日任务最多 20 条");
        }
        for (CalendarDayTaskVo task : tasks) {
            if (task == null || StringUtils.isBlank(task.getId()) || StringUtils.isBlank(task.getContent())) {
                throw new ServiceException("任务 id 与内容不能为空");
            }
            String status = StringUtils.trim(task.getStatus());
            if (status == null || !TASK_STATUS.contains(status.toLowerCase(Locale.ROOT))) {
                throw new ServiceException("任务状态仅支持 pending / done / cancelled");
            }
            task.setStatus(status.toLowerCase(Locale.ROOT));
            task.setContent(task.getContent().trim());
        }
    }

    private String serializeTasks(List<CalendarDayTaskVo> tasks) {
        if (CollUtil.isEmpty(tasks)) {
            return "[]";
        }
        return JSONUtil.toJsonStr(tasks);
    }

    private List<CalendarDayTaskVo> parseTasks(String tasksJson) {
        if (StringUtils.isBlank(tasksJson) || !JSONUtil.isTypeJSONArray(tasksJson)) {
            return Collections.emptyList();
        }
        return JSONUtil.toList(tasksJson, CalendarDayTaskVo.class);
    }

    private DailyCalendarNoteVo toVo(DailyCalendarNote entity) {
        DailyCalendarNoteVo vo = new DailyCalendarNoteVo();
        BeanUtils.copyProperties(entity, vo);
        vo.setTasks(parseTasks(entity.getTasksJson()));
        return vo;
    }
}
