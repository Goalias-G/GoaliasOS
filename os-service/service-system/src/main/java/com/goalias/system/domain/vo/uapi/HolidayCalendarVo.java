package com.goalias.system.domain.vo.uapi;

import lombok.Data;

import java.util.List;

/**
 * 节假日与万年历查询结果。
 * <p>
 * 对应 {@code GET /api/v1/misc/holiday-calendar}，
 * 查询模式由请求参数 {@code date}/{@code month}/{@code year} 三选一决定。
 *
 * @see <a href="https://uapis.cn/docs/api-reference/get-misc-holiday-calendar">API 文档</a>
 */
@Data
public class HolidayCalendarVo {

    /**
     * 查询模式：{@code day} / {@code month} / {@code year}
     */
    private String mode;

    /**
     * 回显的请求参数
     */
    private Query query;

    /**
     * 区间汇总统计
     */
    private Summary summary;

    /**
     * 逐日明细（含农历、干支、法定假日等）
     */
    private List<DayInfo> days;

    /**
     * 节假日事件列表（按 holiday_type 过滤后）
     */
    private List<HolidayEvent> holidays;

    /**
     * 邻近节日（仅 date 模式且 include_nearby=true 时有值）
     */
    private Nearby nearby;

    @Data
    public static class Query {
        /** 按日查询参数，格式 YYYY-MM-DD；非 day 模式为空串 */
        private String date;
        /** 按月查询参数，格式 YYYY-MM；非 month 模式为空串 */
        private String month;
        /** 按年查询参数，格式 YYYY；非 year 模式为空串 */
        private String year;
        /** 时区，默认 Asia/Shanghai */
        private String timezone;
        /** 节日类型过滤，默认 all */
        private String holiday_type;
        /** 地区：CN / HK，默认 CN */
        private String region;
        /** 是否返回邻近节日 */
        private Boolean include_nearby;
        /** 邻近节日数量上限 */
        private Integer nearby_limit;
        /** 是否排除已过去的节日 */
        private Boolean exclude_past;
    }

    @Data
    public static class Summary {
        /** 查询区间总天数 */
        private Integer total_days;
        /** 周末天数 */
        private Integer weekend_days;
        /** 工作日天数（含调休上班） */
        private Integer workdays;
        /** 休息日天数（含周末与法定休假） */
        private Integer rest_days;
        /** 节假日事件总数 */
        private Integer holiday_events;
        /** 法定休息日天数 */
        private Integer legal_rest_days;
        /** 法定调休上班天数 */
        private Integer legal_workdays;
    }

    @Data
    public static class DayInfo {
        /** 公历日期 YYYY-MM-DD */
        private String date;
        /** 公历年 */
        private Integer year;
        /** 公历月 */
        private Integer month;
        /** 公历日 */
        private Integer day;
        /** 中文星期，如「星期三」 */
        private String weekday_cn;
        /** 是否周末 */
        private Boolean is_weekend;
        /** 是否工作日（含调休上班） */
        private Boolean is_workday;
        /** 是否休息日 */
        private Boolean is_rest_day;
        /** 当日是否有节日/节气/法定事件 */
        private Boolean is_holiday;
        /** 法定假日名称，无则为空 */
        private String legal_holiday_name;
        /** 法定类型：rest / workday_adjust */
        private String legal_holiday_type;
        /** 公历节日名 */
        private String solar_festival;
        /** 农历节日名 */
        private String lunar_festival;
        /** 节气名 */
        private String solar_term;
        /** 农历年（数字） */
        private Integer lunar_year;
        /** 农历月（数字） */
        private Integer lunar_month;
        /** 农历日（数字） */
        private Integer lunar_day;
        /** 农历月中文名，如「八月」 */
        private String lunar_month_name;
        /** 农历日中文名，如「初十」 */
        private String lunar_day_name;
        /** 干支年 */
        private String ganzhi_year;
        /** 干支月 */
        private String ganzhi_month;
        /** 干支日 */
        private String ganzhi_day;
    }

    @Data
    public static class HolidayEvent {
        /** 事件日期 YYYY-MM-DD */
        private String date;
        /** 事件名称 */
        private String name;
        /** 事件类型，如 legal_rest / legal_workday_adjust */
        private String type;
        /** 是否为调休上班日（仅部分类型返回） */
        private Boolean is_workday;
    }

    @Data
    public static class Nearby {
        /** 查询日前最近的节日（时间倒序） */
        private List<NearbyDay> previous;
        /** 查询日后最近的节日（时间正序） */
        private List<NearbyDay> next;
    }

    @Data
    public static class NearbyDay {
        /** 聚合日期 */
        private String date;
        /** 当日节日事件 */
        private List<HolidayEvent> events;
    }
}
