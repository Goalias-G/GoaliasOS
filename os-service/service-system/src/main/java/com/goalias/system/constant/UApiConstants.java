package com.goalias.system.constant;

import java.util.List;

/**
 * UApiPro 接口地址与公共常量。
 *
 * @apiNote <a href="https://uapis.cn/">uapi</a>
 */
public interface UApiConstants {

    /** 新闻热榜类型：微博、百度、掘金、抖音、网易云音乐、英雄联盟 */
    List<String> newsTypes = List.of("weibo", "baidu", "juejin", "douyin", "netease-music", "lol");

    /** 连接/读取超时（毫秒） */
    int TIMEOUT_MS = 8_000;

    // ---------- 诗词 / 杂项 ----------
    /** 一言（0 积分） */
    String SAYING = "https://uapis.cn/api/v1/saying";
    /** 热榜（1 积分） */
    String HOT_BOARD = "https://uapis.cn/api/v1/misc/hotboard";
    /** IP 信息 */
    String IP_INFO = "https://uapis.cn/api/v1/network/ipinfo";
    /** 天气查询（2 积分） */
    String WEATHER = "https://uapis.cn/api/v1/misc/weather";
    /** 节假日与万年历（1 积分） */
    String HOLIDAY_CALENDAR = "https://uapis.cn/api/v1/misc/holiday-calendar";

    // ---------- 翻译 / 文本 ----------
    /** 翻译（2 积分） */
    String TRANSLATE = "https://uapis.cn/api/v1/translate/text";
    /** 敏感词检测 */
    String PROFANITY_CHECK = "https://uapis.cn/api/v1/text/profanitycheck";

    // ---------- 图像 ----------
    /** 必应壁纸 */
    String BING_IMAGE = "https://uapis.cn/api/v1/image/bing-daily";

    // ---------- 食物 ----------
    /** 菜谱搜索（1 积分） */
    String FOOD_RECIPE = "https://uapis.cn/api/v1/food/recipe";
    /** 菜谱详情（3 积分） */
    String FOOD_RECIPE_DETAIL = "https://uapis.cn/api/v1/food/recipe/detail";
    /** 食材搜索（1 积分） */
    String FOOD_INGREDIENT = "https://uapis.cn/api/v1/food/ingredient";
    /** 食材营养详情（3 积分） */
    String FOOD_INGREDIENT_DETAIL = "https://uapis.cn/api/v1/food/ingredient/detail";

}
