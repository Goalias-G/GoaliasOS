package com.goalias.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goalias.common.core.exception.ServiceException;
import com.goalias.common.core.utils.StringUtils;
import com.goalias.common.satoken.utils.LoginHelper;
import com.goalias.system.domain.DailyCalendarNote;
import com.goalias.system.domain.bo.DailyCalendarNoteBo;
import com.goalias.system.domain.vo.DailyCalendarNoteVo;
import com.goalias.system.mapper.DailyCalendarNoteMapper;
import com.goalias.system.service.IDailyCalendarNoteService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 日历日笔记 Service 实现
 *
 * @author Goalias
 */
@Service
public class DailyCalendarNoteServiceImpl extends ServiceImpl<DailyCalendarNoteMapper, DailyCalendarNote>
    implements IDailyCalendarNoteService {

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

        Long userId = LoginHelper.getUserId();
        DailyCalendarNote existing = findByUserAndDate(userId, bo.getNoteDate());
        DailyCalendarNote entity = existing != null ? existing : new DailyCalendarNote();
        entity.setUserId(userId);
        entity.setNoteDate(bo.getNoteDate());
        entity.setMoodEmoji(StringUtils.trim(bo.getMoodEmoji()));
        entity.setNote(StringUtils.trim(bo.getNote()));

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

    private DailyCalendarNoteVo toVo(DailyCalendarNote entity) {
        DailyCalendarNoteVo vo = new DailyCalendarNoteVo();
        BeanUtils.copyProperties(entity, vo);
        return vo;
    }
}
