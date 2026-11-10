package com.goalias.system.controller.life;

import com.goalias.common.core.domain.R;
import com.goalias.common.web.core.BaseController;
import com.goalias.system.domain.vo.uapi.IngredientDetailVo;
import com.goalias.system.domain.vo.uapi.IngredientSearchVo;
import com.goalias.system.domain.vo.uapi.RecipeDetailVo;
import com.goalias.system.domain.vo.uapi.RecipeSearchVo;
import com.goalias.system.service.IUApiService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 菜谱与食材 Controller
 * <p>
 * 对接 UApi 食物接口：菜谱搜索/详情、食材搜索/营养详情。
 * 关联关系：菜谱搜索 {@code id} → 菜谱详情；菜谱用料名称可反查食材；
 * 食材搜索 {@code code}/{@code name} → 食材详情；食材名称可再搜相关菜谱。
 *
 * @author Goalias
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/life/food")
public class FoodController extends BaseController {

    private final IUApiService uApiService;

    /**
     * 菜谱搜索
     *
     * @param keyword 菜名或食材关键词（最长 64）
     */
    @GetMapping("/recipe/search")
    public R<RecipeSearchVo> searchRecipe(
        @RequestParam
        @NotBlank(message = "菜谱搜索关键词不能为空")
        @Size(max = 64, message = "菜谱搜索关键词不能超过 64 个字符")
        String keyword) {
        return R.ok(uApiService.searchRecipe(keyword));
    }

    /**
     * 菜谱详情
     * <p>
     * {@code id} 必须原样传递搜索结果中的值（含 {@code xcf:}/{@code dg:} 前缀）。
     *
     * @param id 菜谱 ID
     */
    @GetMapping("/recipe/detail")
    public R<RecipeDetailVo> recipeDetail(
        @RequestParam
        @NotBlank(message = "菜谱 ID 不能为空")
        String id) {
        return R.ok(uApiService.getRecipeDetail(id));
    }

    /**
     * 食材搜索
     *
     * @param keyword 食材关键词（最长 64）
     * @param page    页码 1-100，默认第 1 页
     */
    @GetMapping("/ingredient/search")
    public R<IngredientSearchVo> searchIngredient(
        @RequestParam
        @NotBlank(message = "食材搜索关键词不能为空")
        @Size(max = 64, message = "食材搜索关键词不能超过 64 个字符")
        String keyword,
        @RequestParam(required = false)
        @Min(value = 1, message = "食材搜索页码需在 1-100 之间")
        @Max(value = 100, message = "食材搜索页码需在 1-100 之间")
        Integer page) {
        return R.ok(uApiService.searchIngredient(keyword, page));
    }

    /**
     * 食材营养详情
     * <p>
     * {@code name} 与 {@code code} 至少传一个；同时传时以 {@code code} 为准。
     *
     * @param name 食材名称，可空
     * @param code 搜索结果中的食材编码，可空
     */
    @GetMapping("/ingredient/detail")
    public R<IngredientDetailVo> ingredientDetail(
        @RequestParam(required = false) String name,
        @RequestParam(required = false) String code) {
        return R.ok(uApiService.getIngredientDetail(name, code));
    }

}
