package com.goalias.system.domain.vo.uapi;

import lombok.Data;

import java.util.List;

/**
 * 食材搜索结果。
 * <p>
 * 对应 {@code GET /api/v1/food/ingredient}。
 *
 * @see <a href="https://uapis.cn/docs/api-reference/get-food-ingredient">API 文档</a>
 */
@Data
public class IngredientSearchVo {

    /** 搜索关键词回显 */
    private String keyword;

    /** 本页返回条数 */
    private Integer count;

    /** 总页数 */
    private Integer total_pages;

    /** 食材列表（按相关度排序） */
    private List<Item> items;

    @Data
    public static class Item {
        /**
         * 食材编码，传给详情接口的 {@code code} 参数
         */
        private String code;
        /** 食材名称 */
        private String name;
        /** 每 100g 热量（kcal） */
        private String calory;
        /** 热量对应克重基准，通常为 100 */
        private String weight;
        /**
         * 健康灯：1 绿（推荐）/ 2 黄（适量）/ 3 红（限制）
         */
        private Integer health_light;
        /** 缩略图 URL */
        private String thumb_image_url;
        /** 每 100g 碳水化合物（g） */
        private Double carbohydrate;
    }
}
