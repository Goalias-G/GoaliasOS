package com.goalias.system.domain.vo.uapi;

import lombok.Data;

import java.util.List;

/**
 * 菜谱搜索结果。
 * <p>
 * 对应 {@code GET /api/v1/food/recipe}。
 *
 * @see <a href="https://uapis.cn/docs/api-reference/get-food-recipe">API 文档</a>
 */
@Data
public class RecipeSearchVo {

    /** 搜索关键词回显 */
    private String keyword;

    /** 本次返回条数 */
    private Integer count;

    /** 菜谱列表 */
    private List<Item> items;

    @Data
    public static class Item {
        /**
         * 菜谱唯一 ID（含来源前缀，如 {@code xcf:} / {@code dg:}），
         * 需原样传给详情接口，勿自行拼接或改写。
         */
        private String id;
        /** 菜谱标题 */
        private String title;
        /** 封面图 URL */
        private String cover;
    }
}
