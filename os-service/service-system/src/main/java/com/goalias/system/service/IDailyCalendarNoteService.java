package com.goalias.system.service;

import com.goalias.system.domain.bo.DailyCalendarNoteBo;
import com.goalias.system.domain.vo.DailyCalendarNoteVo;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * 日历日笔记 Service
 *
 * @author Goalias
 */
public interface IDailyCalendarNoteService {

    /**
     * 按月份查询当前用户笔记（用于日历点缀）
     */
    List<DailyCalendarNoteVo> listByMonth(YearMonth month);

    /**
     * 按日期查询当前用户笔记，无则返回 null
     */
    DailyCalendarNoteVo getByDate(LocalDate date);

    /**
     * 按日期保存（存在则更新，不存在则新增）
     */
    DailyCalendarNoteVo saveByDate(DailyCalendarNoteBo bo);
}
