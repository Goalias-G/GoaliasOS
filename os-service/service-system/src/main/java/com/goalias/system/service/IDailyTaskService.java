package com.goalias.system.service;

import com.goalias.common.web.domain.PageQuery;
import com.goalias.common.web.domain.TableDataInfo;
import com.goalias.system.domain.DailyTask;
import com.goalias.system.domain.bo.DailyTaskBo;
import com.goalias.system.domain.vo.DailyTaskBoardVo;
import com.goalias.system.domain.vo.DailyTaskCalendarMarkVo;
import com.goalias.system.domain.vo.DailyTaskOverviewVo;
import com.goalias.system.domain.vo.DailyTaskVo;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * 个人任务 Service
 *
 * @author Goalias
 */
public interface IDailyTaskService {

    DailyTaskVo queryById(Long id);

    TableDataInfo<DailyTaskVo> queryPageList(DailyTaskBo bo, PageQuery pageQuery);

    List<DailyTaskVo> queryList(DailyTaskBo bo);

    /**
     * 供定时任务 / MCP / 复盘按用户查询（不依赖登录态）
     */
    List<DailyTask> listByUser(Long userId, DailyTaskBo bo);

    DailyTaskBoardVo board(String periodType, LocalDate anchorDate);

    /**
     * 指定日期涉及的全部周期任务（日/周/月/年分层）
     */
    DailyTaskOverviewVo overview(LocalDate date);

    List<DailyTaskCalendarMarkVo> calendarMarks(YearMonth month);

    DailyTaskVo insertByBo(DailyTaskBo bo);

    DailyTaskVo updateByBo(DailyTaskBo bo);

    Boolean deleteById(Long id);

    /**
     * 按用户删除（AI Tool 异步线程无 LoginHelper 时使用）
     */
    Boolean deleteByIdForUser(Long id, Long userId);

    /**
     * 将过期 pending/doing 置为 delayed，返回影响行数
     */
    int markDelayedBefore(LocalDate today);

    /**
     * 更新提醒位图
     */
    void updateRemindInfo(Long id, int remindMask);

    /**
     * 查询活跃任务（pending/doing/delayed），截止日落在区间内（供提醒调度）
     */
    List<DailyTask> listActiveDueBetween(LocalDate beginDue, LocalDate endDue);

    /**
     * 查询与月份窗口相交的任务（供月度复盘）
     */
    List<DailyTask> listIntersectingMonth(Long userId, LocalDate monthStart, LocalDate monthEndInclusive);
}
