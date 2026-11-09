package com.goalias.system.service;

import com.goalias.system.domain.vo.uapi.HolidayCalendarVo;
import com.goalias.system.domain.vo.uapi.HomeInfoVo;
import com.goalias.system.domain.vo.uapi.IngredientDetailVo;
import com.goalias.system.domain.vo.uapi.IngredientSearchVo;
import com.goalias.system.domain.vo.uapi.RecipeDetailVo;
import com.goalias.system.domain.vo.uapi.RecipeSearchVo;

/**
 * UApiPro 第三方接口封装。
 * <p>
 * 超时、鉴权失败、业务错误统一抛出 {@link com.goalias.common.core.exception.ServiceException}；
 * 首页弱依赖接口（一言/热榜/天气）失败时返回 {@code null}，由调用方降级。
 */
public interface IUApiService {

    /**
     * 一言（0 积分）
     *
     * @return 文案；失败返回 null
     */
    String saying();

    /**
     * 热榜（1 积分）
     *
     * @param type 榜单类型，见 {@link com.goalias.system.constant.UApiConstants#newsTypes}
     * @return 热榜；失败返回 null
     */
    HomeInfoVo.HotBoard getHotBoard(String type);

    /**
     * 天气（2 积分）
     *
     * @param city 城市名或归属地片段
     * @return 天气；失败返回 null
     */
    HomeInfoVo.Weather getWeather(String city);

    /**
     * 文本翻译（2 积分）
     *
     * @param text       原文
     * @param toLanguage 目标语言，如 zh-CHS
     * @return 译文
     */
    String translate(String text, String toLanguage);

    /**
     * 节假日与万年历（1 积分）。
     * <p>
     * {@code date}、{@code month}、{@code year} 三选一，其余参数走接口默认值
     * （timezone=Asia/Shanghai、holiday_type=all、region=CN 等）。
     *
     * @param date  按日：YYYY-MM-DD，可空
     * @param month 按月：YYYY-MM，可空
     * @param year  按年：YYYY，可空
     */
    HolidayCalendarVo getHolidayCalendar(String date, String month, String year);

    /**
     * 菜谱搜索（1 积分）
     *
     * @param keyword 菜名或食材关键词，最长 64 字符
     */
    RecipeSearchVo searchRecipe(String keyword);

    /**
     * 菜谱详情（3 积分）
     *
     * @param id 搜索结果中的菜谱 ID（含 xcf:/dg: 前缀，需原样传递）
     */
    RecipeDetailVo getRecipeDetail(String id);

    /**
     * 食材搜索（1 积分）
     *
     * @param keyword 食材关键词，最长 64 字符
     * @param page    页码 1-100，传 null 时用接口默认第 1 页
     */
    IngredientSearchVo searchIngredient(String keyword, Integer page);

    /**
     * 食材营养详情（3 积分）。
     * <p>
     * {@code name} 与 {@code code} 至少传一个；同时传时以 {@code code} 为准。
     *
     * @param name 食材名称，可空
     * @param code 搜索结果中的食材编码，可空
     */
    IngredientDetailVo getIngredientDetail(String name, String code);
}
