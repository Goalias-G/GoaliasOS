package com.goalias.system.domain.vo.uapi;

import lombok.Data;

import java.util.List;

/**
 * 菜谱详情。
 * <p>
 * 对应 {@code GET /api/v1/food/recipe/detail}，需传入搜索接口返回的 {@code id}。
 *
 * @see <a href="https://uapis.cn/docs/api-reference/get-food-recipe-detail">API 文档</a>
 */
@Data
public class RecipeDetailVo {

    /** 菜谱 ID（含来源前缀） */
    private String id;
    /** 菜谱标题 */
    private String title;
    /** 封面图 URL */
    private String cover;
    /** 菜谱简介 */
    private String description;
    /** 分类，如「家常菜」 */
    private String category;
    /** 评分（满分 10） */
    private String rating;
    /** 用料列表，如「鸡蛋 4个」 */
    private List<String> ingredients;
    /** 烹饪步骤 */
    private List<Step> steps;

    @Data
    public static class Step {
        /** 步骤序号，从 1 开始 */
        private Integer step;
        /** 步骤文字说明 */
        private String text;
        /** 步骤配图，可能为空 */
        private String image;
    }
}
