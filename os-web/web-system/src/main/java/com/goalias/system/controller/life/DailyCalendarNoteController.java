package com.goalias.system.controller.life;

import com.goalias.common.core.domain.R;
import com.goalias.common.web.core.BaseController;
import com.goalias.system.domain.bo.DailyCalendarNoteBo;
import com.goalias.system.domain.vo.DailyCalendarNoteVo;
import com.goalias.system.service.IDailyCalendarNoteService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * 日历日笔记 Controller
 *
 * @author Goalias
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/life/calendar-note")
public class DailyCalendarNoteController extends BaseController {

    private final IDailyCalendarNoteService dailyCalendarNoteService;

    /**
     * 按月查询笔记列表
     *
     * @param month 月份，格式 YYYY-MM
     */
    @GetMapping("/month")
    public R<List<DailyCalendarNoteVo>> listByMonth(
        @RequestParam
        @NotBlank(message = "月份不能为空")
        @Pattern(regexp = "^\\d{4}-\\d{2}$", message = "月份格式应为 YYYY-MM")
        String month) {
        return R.ok(dailyCalendarNoteService.listByMonth(YearMonth.parse(month)));
    }

    /**
     * 按日查询笔记
     *
     * @param date 日期 YYYY-MM-DD
     */
    @GetMapping("/day")
    public R<DailyCalendarNoteVo> getByDate(
        @RequestParam
        @DateTimeFormat(pattern = "yyyy-MM-dd")
        LocalDate date) {
        return R.ok(dailyCalendarNoteService.getByDate(date));
    }

    /**
     * 按日期保存（upsert）
     */
    @PutMapping
    public R<DailyCalendarNoteVo> save(@Validated @RequestBody DailyCalendarNoteBo bo) {
        return R.ok(dailyCalendarNoteService.saveByDate(bo));
    }
}
