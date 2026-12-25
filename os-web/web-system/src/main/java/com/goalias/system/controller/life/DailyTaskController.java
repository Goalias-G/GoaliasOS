package com.goalias.system.controller.life;

import com.goalias.common.core.domain.R;
import com.goalias.common.core.validate.AddGroup;
import com.goalias.common.core.validate.EditGroup;
import com.goalias.common.web.core.BaseController;
import com.goalias.common.web.domain.PageQuery;
import com.goalias.common.web.domain.TableDataInfo;
import com.goalias.system.domain.bo.DailyTaskBo;
import com.goalias.system.domain.vo.DailyTaskBoardVo;
import com.goalias.system.domain.vo.DailyTaskCalendarMarkVo;
import com.goalias.system.domain.vo.DailyTaskOverviewVo;
import com.goalias.system.domain.vo.DailyTaskVo;
import com.goalias.system.service.IDailyTaskService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * 个人任务 Controller
 *
 * @author Goalias
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/life/tasks")
public class DailyTaskController extends BaseController {

    private final IDailyTaskService dailyTaskService;

    /**
     * 分页/条件查询
     */
    @GetMapping
    public TableDataInfo<DailyTaskVo> list(DailyTaskBo bo, PageQuery pageQuery) {
        return dailyTaskService.queryPageList(bo, pageQuery);
    }

    /**
     * 周期看板
     */
    @GetMapping("/board")
    public R<DailyTaskBoardVo> board(
        @RequestParam @NotBlank(message = "周期类型不能为空") String periodType,
        @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate anchorDate) {
        return R.ok(dailyTaskService.board(periodType, anchorDate));
    }

    /**
     * 当日涉及任务总览（日/周/月/年分层）
     */
    @GetMapping("/overview")
    public R<DailyTaskOverviewVo> overview(
        @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate date) {
        return R.ok(dailyTaskService.overview(date));
    }

    /**
     * 月历日任务角标
     */
    @GetMapping("/calendar-marks")
    public R<List<DailyTaskCalendarMarkVo>> calendarMarks(
        @RequestParam
        @NotBlank(message = "月份不能为空")
        @Pattern(regexp = "^\\d{4}-\\d{2}$", message = "月份格式应为 YYYY-MM")
        String month) {
        return R.ok(dailyTaskService.calendarMarks(YearMonth.parse(month)));
    }

    /**
     * 详情
     */
    @GetMapping("/{id}")
    public R<DailyTaskVo> getInfo(@PathVariable @NotNull Long id) {
        return R.ok(dailyTaskService.queryById(id));
    }

    /**
     * 新建
     */
    @PostMapping
    public R<DailyTaskVo> add(@Validated(AddGroup.class) @RequestBody DailyTaskBo bo) {
        return R.ok(dailyTaskService.insertByBo(bo));
    }

    /**
     * 编辑
     */
    @PutMapping("/{id}")
    public R<DailyTaskVo> edit(@PathVariable Long id,
                               @Validated(EditGroup.class) @RequestBody DailyTaskBo bo) {
        bo.setId(id);
        return R.ok(dailyTaskService.updateByBo(bo));
    }

    /**
     * 删除
     */
    @DeleteMapping("/{id}")
    public R<Void> remove(@PathVariable @NotNull Long id) {
        return toAjax(dailyTaskService.deleteById(id));
    }
}
