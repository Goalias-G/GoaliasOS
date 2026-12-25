package com.goalias.system.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goalias.common.core.exception.ServiceException;
import com.goalias.common.core.utils.StringUtils;
import com.goalias.common.satoken.utils.LoginHelper;
import com.goalias.common.web.domain.PageQuery;
import com.goalias.common.web.domain.TableDataInfo;
import com.goalias.system.domain.DailyTask;
import com.goalias.system.domain.bo.DailyTaskBo;
import com.goalias.system.domain.vo.DailyTaskBoardVo;
import com.goalias.system.domain.vo.DailyTaskCalendarMarkVo;
import com.goalias.system.domain.vo.DailyTaskOverviewVo;
import com.goalias.system.domain.vo.DailyTaskVo;
import com.goalias.system.enums.TaskKind;
import com.goalias.system.enums.TaskPeriodType;
import com.goalias.system.enums.TaskStatus;
import com.goalias.system.mapper.DailyTaskMapper;
import com.goalias.system.service.IDailyTaskService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 个人任务 Service 实现
 *
 * @author Goalias
 */
@Service
public class DailyTaskServiceImpl extends ServiceImpl<DailyTaskMapper, DailyTask> implements IDailyTaskService {

    @Override
    public DailyTaskVo queryById(Long id) {
        DailyTask entity = requireOwned(id, null);
        return toVo(entity);
    }

    @Override
    public TableDataInfo<DailyTaskVo> queryPageList(DailyTaskBo bo, PageQuery pageQuery) {
        Long userId = resolveUserId(bo != null ? bo.getUserId() : null);
        LambdaQueryWrapper<DailyTask> lqw = buildQueryWrapper(userId, bo);
        Page<DailyTask> page = baseMapper.selectPage(pageQuery.build(), lqw);
        Page<DailyTaskVo> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(page.getRecords().stream().map(this::toVo).collect(Collectors.toList()));
        return TableDataInfo.build(voPage);
    }

    @Override
    public List<DailyTaskVo> queryList(DailyTaskBo bo) {
        Long userId = resolveUserId(bo != null ? bo.getUserId() : null);
        return listByUser(userId, bo).stream().map(this::toVo).collect(Collectors.toList());
    }

    @Override
    public List<DailyTask> listByUser(Long userId, DailyTaskBo bo) {
        return baseMapper.selectList(buildQueryWrapper(userId, bo));
    }

    @Override
    public DailyTaskBoardVo board(String periodType, LocalDate anchorDate) {
        TaskPeriodType type = requirePeriodType(periodType);
        LocalDate anchor = anchorDate != null ? anchorDate : LocalDate.now();
        LocalDate[] window = normalizePeriod(type, anchor);
        Long userId = resolveUserId(null);

        DailyTaskBo bo = new DailyTaskBo();
        bo.setPeriodType(type.getCode());
        bo.setWindowStart(window[0]);
        bo.setWindowEnd(window[1]);
        List<DailyTaskVo> tasks = listByUser(userId, bo).stream().map(this::toVo).collect(Collectors.toList());

        DailyTaskBoardVo board = new DailyTaskBoardVo();
        board.setPeriodType(type.getCode());
        board.setPeriodStart(window[0]);
        board.setPeriodEnd(window[1]);
        board.setTasks(tasks);
        fillBoardCounts(board, tasks);
        return board;
    }

    @Override
    public DailyTaskOverviewVo overview(LocalDate date) {
        LocalDate anchor = date != null ? date : LocalDate.now();
        Long userId = resolveUserId(null);
        List<DailyTask> tasks = baseMapper.selectList(Wrappers.<DailyTask>lambdaQuery()
            .eq(DailyTask::getUserId, userId)
            .le(DailyTask::getPeriodStart, anchor)
            .ge(DailyTask::getPeriodEnd, anchor)
            .orderByAsc(DailyTask::getDueDate)
            .orderByAsc(DailyTask::getSortOrder)
            .orderByDesc(DailyTask::getId));

        DailyTaskOverviewVo overview = new DailyTaskOverviewVo();
        overview.setDate(anchor);
        List<DailyTaskBoardVo> groups = new ArrayList<>();
        for (TaskPeriodType type : TaskPeriodType.values()) {
            LocalDate[] window = normalizePeriod(type, anchor);
            List<DailyTaskVo> groupTasks = tasks.stream()
                .filter(t -> type.getCode().equals(t.getPeriodType()))
                .map(this::toVo)
                .collect(Collectors.toList());
            DailyTaskBoardVo group = new DailyTaskBoardVo();
            group.setPeriodType(type.getCode());
            group.setPeriodStart(window[0]);
            group.setPeriodEnd(window[1]);
            group.setTasks(groupTasks);
            fillBoardCounts(group, groupTasks);
            groups.add(group);
            overview.setTotal(overview.getTotal() + group.getTotal());
            overview.setPending(overview.getPending() + group.getPending());
            overview.setDoing(overview.getDoing() + group.getDoing());
            overview.setDone(overview.getDone() + group.getDone());
            overview.setCancelled(overview.getCancelled() + group.getCancelled());
            overview.setDelayed(overview.getDelayed() + group.getDelayed());
        }
        overview.setGroups(groups);
        return overview;
    }

    private void fillBoardCounts(DailyTaskBoardVo board, List<DailyTaskVo> tasks) {
        board.setTotal(tasks.size());
        board.setPending(0);
        board.setDoing(0);
        board.setDone(0);
        board.setCancelled(0);
        board.setDelayed(0);
        for (DailyTaskVo task : tasks) {
            switch (StringUtils.blankToDefault(task.getStatus(), "")) {
                case "pending" -> board.setPending(board.getPending() + 1);
                case "doing" -> board.setDoing(board.getDoing() + 1);
                case "done" -> board.setDone(board.getDone() + 1);
                case "cancelled" -> board.setCancelled(board.getCancelled() + 1);
                case "delayed" -> board.setDelayed(board.getDelayed() + 1);
                default -> {
                }
            }
        }
    }

    @Override
    public List<DailyTaskCalendarMarkVo> calendarMarks(YearMonth month) {
        if (month == null) {
            throw new ServiceException("月份不能为空");
        }
        Long userId = resolveUserId(null);
        LocalDate start = month.atDay(1);
        LocalDate end = month.atEndOfMonth();
        List<DailyTask> tasks = baseMapper.selectList(Wrappers.<DailyTask>lambdaQuery()
            .eq(DailyTask::getUserId, userId)
            .eq(DailyTask::getPeriodType, TaskPeriodType.DAY.getCode())
            .ge(DailyTask::getDueDate, start)
            .le(DailyTask::getDueDate, end));

        Map<LocalDate, DailyTaskCalendarMarkVo> map = new LinkedHashMap<>();
        for (DailyTask task : tasks) {
            LocalDate date = task.getDueDate();
            DailyTaskCalendarMarkVo mark = map.computeIfAbsent(date, d -> {
                DailyTaskCalendarMarkVo m = new DailyTaskCalendarMarkVo();
                m.setDate(d);
                return m;
            });
            switch (StringUtils.blankToDefault(task.getStatus(), "")) {
                case "pending" -> mark.setPending(mark.getPending() + 1);
                case "doing" -> mark.setDoing(mark.getDoing() + 1);
                case "done" -> mark.setDone(mark.getDone() + 1);
                case "delayed" -> mark.setDelayed(mark.getDelayed() + 1);
                case "cancelled" -> mark.setCancelled(mark.getCancelled() + 1);
                default -> {
                }
            }
        }
        return new ArrayList<>(map.values());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DailyTaskVo insertByBo(DailyTaskBo bo) {
        Long userId = resolveUserId(bo != null ? bo.getUserId() : null);
        DailyTask entity = new DailyTask();
        fillEntityFromBo(entity, bo, true);
        entity.setUserId(userId);
        entity.setRemindMask(0);
        baseMapper.insert(entity);
        return toVo(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DailyTaskVo updateByBo(DailyTaskBo bo) {
        if (bo == null || bo.getId() == null) {
            throw new ServiceException("任务 id 不能为空");
        }
        DailyTask entity = requireOwned(bo.getId(), bo.getUserId());
        fillEntityFromBo(entity, bo, false);
        baseMapper.updateById(entity);
        return toVo(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteById(Long id) {
        requireOwned(id, null);
        return baseMapper.deleteById(id) > 0;
    }

    @Override
    public Boolean deleteByIdForUser(Long id, Long userId) {
        requireOwned(id, userId);
        return baseMapper.deleteById(id) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int markDelayedBefore(LocalDate today) {
        if (today == null) {
            today = LocalDate.now();
        }
        LambdaUpdateWrapper<DailyTask> uw = Wrappers.lambdaUpdate();
        uw.lt(DailyTask::getDueDate, today)
            .in(DailyTask::getStatus, TaskStatus.PENDING.getCode(), TaskStatus.DOING.getCode())
            .set(DailyTask::getStatus, TaskStatus.DELAYED.getCode())
            .set(DailyTask::getUpdateTime, new Date());
        return baseMapper.update(null, uw);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateRemindInfo(Long id, int remindMask) {
        LambdaUpdateWrapper<DailyTask> uw = Wrappers.lambdaUpdate();
        uw.eq(DailyTask::getId, id)
            .set(DailyTask::getRemindMask, remindMask)
            .set(DailyTask::getLastRemindAt, new Date())
            .set(DailyTask::getUpdateTime, new Date());
        baseMapper.update(null, uw);
    }

    @Override
    public List<DailyTask> listActiveDueBetween(LocalDate beginDue, LocalDate endDue) {
        return baseMapper.selectList(Wrappers.<DailyTask>lambdaQuery()
            .in(DailyTask::getStatus, TaskStatus.PENDING.getCode(), TaskStatus.DOING.getCode(), TaskStatus.DELAYED.getCode())
            .ge(beginDue != null, DailyTask::getDueDate, beginDue)
            .le(endDue != null, DailyTask::getDueDate, endDue)
            .orderByAsc(DailyTask::getUserId)
            .orderByAsc(DailyTask::getDueDate));
    }

    @Override
    public List<DailyTask> listIntersectingMonth(Long userId, LocalDate monthStart, LocalDate monthEndInclusive) {
        return baseMapper.selectList(Wrappers.<DailyTask>lambdaQuery()
            .eq(userId != null, DailyTask::getUserId, userId)
            .le(DailyTask::getPeriodStart, monthEndInclusive)
            .ge(DailyTask::getPeriodEnd, monthStart)
            .orderByAsc(DailyTask::getDueDate)
            .orderByAsc(DailyTask::getId));
    }

    private LambdaQueryWrapper<DailyTask> buildQueryWrapper(Long userId, DailyTaskBo bo) {
        DailyTaskBo query = bo != null ? bo : new DailyTaskBo();
        LambdaQueryWrapper<DailyTask> lqw = Wrappers.lambdaQuery();
        lqw.eq(userId != null, DailyTask::getUserId, userId)
            .eq(StringUtils.isNotBlank(query.getPeriodType()), DailyTask::getPeriodType, normalizePeriodCode(query.getPeriodType()))
            .eq(StringUtils.isNotBlank(query.getStatus()), DailyTask::getStatus, normalizeStatusCode(query.getStatus()))
            .eq(StringUtils.isNotBlank(query.getTaskType()), DailyTask::getTaskType, TaskKind.normalize(query.getTaskType()))
            .ge(query.getBeginDueDate() != null, DailyTask::getDueDate, query.getBeginDueDate())
            .le(query.getEndDueDate() != null, DailyTask::getDueDate, query.getEndDueDate());

        if (query.getWindowStart() != null && query.getWindowEnd() != null) {
            // 周期窗口相交：period_start <= windowEnd AND period_end >= windowStart
            lqw.le(DailyTask::getPeriodStart, query.getWindowEnd())
                .ge(DailyTask::getPeriodEnd, query.getWindowStart());
        } else if (query.getWindowStart() != null) {
            lqw.ge(DailyTask::getPeriodEnd, query.getWindowStart());
        } else if (query.getWindowEnd() != null) {
            lqw.le(DailyTask::getPeriodStart, query.getWindowEnd());
        }

        if (StringUtils.isNotBlank(query.getKeyword())) {
            String kw = query.getKeyword().trim();
            lqw.and(w -> w.like(DailyTask::getTitle, kw).or().like(DailyTask::getContent, kw));
        }

        lqw.orderByAsc(DailyTask::getDueDate)
            .orderByAsc(DailyTask::getSortOrder)
            .orderByDesc(DailyTask::getId);
        return lqw;
    }

    private void fillEntityFromBo(DailyTask entity, DailyTaskBo bo, boolean creating) {
        if (bo == null) {
            throw new ServiceException("任务参数不能为空");
        }
        TaskPeriodType periodType = requirePeriodType(bo.getPeriodType());
        String statusCode = StringUtils.isNotBlank(bo.getStatus())
            ? normalizeStatusCode(bo.getStatus())
            : TaskStatus.PENDING.getCode();
        if (!TaskStatus.isValid(statusCode)) {
            throw new ServiceException("任务状态不合法");
        }
        if (!TaskKind.isValidOrBlank(bo.getTaskType())) {
            throw new ServiceException("任务类型仅支持空 / first_time / habit");
        }

        String title = StringUtils.trim(bo.getTitle());
        if (StringUtils.isBlank(title)) {
            throw new ServiceException("任务标题不能为空");
        }

        LocalDate[] window;
        if (bo.getPeriodStart() != null && bo.getPeriodEnd() != null) {
            window = new LocalDate[]{bo.getPeriodStart(), bo.getPeriodEnd()};
            if (window[0].isAfter(window[1])) {
                throw new ServiceException("周期开始不能晚于周期结束");
            }
        } else {
            LocalDate anchor = bo.getAnchorDate() != null
                ? bo.getAnchorDate()
                : (bo.getDueDate() != null ? bo.getDueDate() : LocalDate.now());
            window = normalizePeriod(periodType, anchor);
        }

        // 截止默认取周期结束日
        LocalDate dueDate = bo.getDueDate() != null ? bo.getDueDate() : window[1];

        entity.setTitle(title);
        entity.setContent(StringUtils.trim(bo.getContent()));
        entity.setPeriodType(periodType.getCode());
        entity.setPeriodStart(window[0]);
        entity.setPeriodEnd(window[1]);
        entity.setDueDate(dueDate);
        entity.setStatus(statusCode);
        entity.setTaskType(TaskKind.normalize(bo.getTaskType()));
        entity.setSortOrder(bo.getSortOrder() != null ? bo.getSortOrder() : (creating ? 0 : entity.getSortOrder()));
        entity.setRemark(StringUtils.trim(bo.getRemark()));

        if (TaskStatus.DONE.getCode().equals(statusCode)) {
            if (entity.getCompleteTime() == null) {
                entity.setCompleteTime(new Date());
            }
        } else {
            entity.setCompleteTime(null);
        }
    }

    /**
     * 按周期类型归一化窗口：日=当天；周=周一~周日；月=月初~月末；年=年初~年末
     */
    public static LocalDate[] normalizePeriod(TaskPeriodType type, LocalDate anchor) {
        Objects.requireNonNull(type, "periodType");
        Objects.requireNonNull(anchor, "anchor");
        return switch (type) {
            case DAY -> new LocalDate[]{anchor, anchor};
            case WEEK -> {
                LocalDate start = anchor.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                LocalDate end = anchor.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));
                yield new LocalDate[]{start, end};
            }
            case MONTH -> {
                YearMonth ym = YearMonth.from(anchor);
                yield new LocalDate[]{ym.atDay(1), ym.atEndOfMonth()};
            }
            case YEAR -> new LocalDate[]{
                LocalDate.of(anchor.getYear(), 1, 1),
                LocalDate.of(anchor.getYear(), 12, 31)
            };
        };
    }

    private Long resolveUserId(Long fallback) {
        Long userId = LoginHelper.getUserId();
        if (userId == null) {
            userId = fallback;
        }
        if (userId == null) {
            throw new ServiceException("无法识别当前用户");
        }
        return userId;
    }

    private DailyTask requireOwned(Long id, Long fallbackUserId) {
        if (id == null) {
            throw new ServiceException("任务 id 不能为空");
        }
        DailyTask entity = baseMapper.selectById(id);
        if (entity == null) {
            throw new ServiceException("任务不存在");
        }
        Long userId = LoginHelper.getUserId();
        if (userId == null) {
            userId = fallbackUserId;
        }
        if (userId != null && !Objects.equals(userId, entity.getUserId())) {
            throw new ServiceException("无权操作该任务");
        }
        return entity;
    }

    private TaskPeriodType requirePeriodType(String code) {
        TaskPeriodType type = TaskPeriodType.fromCode(code);
        if (type == null) {
            throw new ServiceException("周期类型仅支持 day / week / month / year");
        }
        return type;
    }

    private String normalizePeriodCode(String code) {
        TaskPeriodType type = TaskPeriodType.fromCode(code);
        return type == null ? code : type.getCode();
    }

    private String normalizeStatusCode(String code) {
        if (code == null) {
            return null;
        }
        return code.trim().toLowerCase(Locale.ROOT);
    }

    private DailyTaskVo toVo(DailyTask entity) {
        DailyTaskVo vo = new DailyTaskVo();
        BeanUtil.copyProperties(entity, vo);
        LocalDate today = LocalDate.now();
        boolean overdue = entity.getDueDate() != null
            && entity.getDueDate().isBefore(today)
            && (TaskStatus.PENDING.getCode().equals(entity.getStatus())
            || TaskStatus.DOING.getCode().equals(entity.getStatus()));
        vo.setOverdue(overdue);
        return vo;
    }
}
