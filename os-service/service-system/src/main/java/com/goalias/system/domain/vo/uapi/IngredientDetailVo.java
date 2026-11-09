package com.goalias.system.domain.vo.uapi;

import lombok.Data;

import java.util.List;

/**
 * 食材营养详情。
 * <p>
 * 对应 {@code GET /api/v1/food/ingredient/detail}，
 * 参数 {@code name} 与 {@code code} 至少传一个；同时传时以 {@code code} 为准。
 *
 * @see <a href="https://uapis.cn/docs/api-reference/get-food-ingredient-detail">API 文档</a>
 */
@Data
public class IngredientDetailVo {

    /** 食材编码 */
    private String code;
    /** 食材名称 */
    private String name;
    /** 每 100g 热量（kcal） */
    private String calory;
    /** 每 100g 热量（kJ） */
    private String calory_kj;
    /** 营养数据对应克重基准，通常为 100 */
    private String weight;
    /**
     * 健康灯：1 绿（推荐）/ 2 黄（适量）/ 3 红（限制）
     */
    private Integer health_light;
    /** 是否为液体食材 */
    private Boolean is_liquid;
    /** 缩略图 URL */
    private String thumb_image_url;
    /** 大图 URL */
    private String large_image_url;
    /** 每 100g 蛋白质（g） */
    private String protein;
    /** 每 100g 脂肪（g） */
    private String fat;
    /** 每 100g 膳食纤维（g） */
    private String fiber_dietary;
    /** 每 100g 碳水化合物（g） */
    private String carbohydrate;
    /** 每 100g 钠（mg） */
    private String natrium;
    /** 升糖指数 GI */
    private String gi;
    /** 升糖负荷 GL */
    private String gl;
    /** 食用评价文案，如「推荐食用」 */
    private String appraise;
    /** 常见家用计量单位换算 */
    private List<Unit> units;

    @Data
    public static class Unit {
        /** 数量，如「1」 */
        private String amount;
        /** 单位，如「颗」 */
        private String unit;
        /** 对应克重 */
        private String weight;
        /** 该计量下的热量（kcal） */
        private String calory;
    }
}
