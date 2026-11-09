package com.goalias.system.service.impl;

import cn.hutool.http.HttpException;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.goalias.common.core.exception.ServiceException;
import com.goalias.common.core.utils.StringUtils;
import com.goalias.system.constant.UApiConstants;
import com.goalias.system.domain.vo.uapi.HolidayCalendarVo;
import com.goalias.system.domain.vo.uapi.HomeInfoVo;
import com.goalias.system.domain.vo.uapi.IngredientDetailVo;
import com.goalias.system.domain.vo.uapi.IngredientSearchVo;
import com.goalias.system.domain.vo.uapi.RecipeDetailVo;
import com.goalias.system.domain.vo.uapi.RecipeSearchVo;
import com.goalias.system.service.IUApiService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * UApiPro HTTP 客户端实现：统一超时、鉴权与错误转换。
 */
@Slf4j
@Service
public class UApiServiceImpl implements IUApiService {

    @Value("${uapi.apiKey}")
    private String apiKey;

    @Override
    public String saying() {
        return softCall("一言", () -> {
            JSONObject body = getJson(UApiConstants.SAYING, null);
            return body.getStr("text");
        });
    }

    @Override
    public HomeInfoVo.HotBoard getHotBoard(String type) {
        return softCall("热榜", () -> {
            Map<String, Object> form = new HashMap<>(1);
            form.put("type", type);
            JSONObject body = getJson(UApiConstants.HOT_BOARD, form);
            return body.toBean(HomeInfoVo.HotBoard.class);
        });
    }

    @Override
    public HomeInfoVo.Weather getWeather(String city) {
        return softCall("天气", () -> {
            Map<String, Object> form = new HashMap<>(1);
            form.put("city", city);
            JSONObject body = getJson(UApiConstants.WEATHER, form);
            return body.toBean(HomeInfoVo.Weather.class);
        });
    }

    @Override
    public String translate(String text, String toLanguage) {
        if (StringUtils.isBlank(text)) {
            throw new ServiceException("翻译文本不能为空");
        }
        JSONObject request = new JSONObject();
        request.set("text", text);
        request.set("to_lang", StringUtils.blankToDefault(toLanguage, "zh-CHS"));
        JSONObject body = postJson(UApiConstants.TRANSLATE, request.toString());
        String translate = body.getStr("translate");
        if (StringUtils.isBlank(translate)) {
            throw new ServiceException("翻译结果为空");
        }
        return translate;
    }

    @Override
    public HolidayCalendarVo getHolidayCalendar(String date, String month, String year) {
        boolean hasDate = StringUtils.isNotBlank(date);
        boolean hasMonth = StringUtils.isNotBlank(month);
        boolean hasYear = StringUtils.isNotBlank(year);
        int provided = (hasDate ? 1 : 0) + (hasMonth ? 1 : 0) + (hasYear ? 1 : 0);
        if (provided != 1) {
            throw new ServiceException("节假日查询请在 date / month / year 中恰好指定一个");
        }

        Map<String, Object> form = new HashMap<>(1);
        if (hasDate) {
            form.put("date", date.trim());
        } else if (hasMonth) {
            form.put("month", month.trim());
        } else {
            form.put("year", year.trim());
        }
        return getJson(UApiConstants.HOLIDAY_CALENDAR, form).toBean(HolidayCalendarVo.class);
    }

    @Override
    public RecipeSearchVo searchRecipe(String keyword) {
        if (StringUtils.isBlank(keyword)) {
            throw new ServiceException("菜谱搜索关键词不能为空");
        }
        if (keyword.trim().length() > 64) {
            throw new ServiceException("菜谱搜索关键词不能超过 64 个字符");
        }
        Map<String, Object> form = new HashMap<>(1);
        form.put("keyword", keyword.trim());
        return getJson(UApiConstants.FOOD_RECIPE, form).toBean(RecipeSearchVo.class);
    }

    @Override
    public RecipeDetailVo getRecipeDetail(String id) {
        if (StringUtils.isBlank(id)) {
            throw new ServiceException("菜谱 ID 不能为空");
        }
        Map<String, Object> form = new HashMap<>(1);
        form.put("id", id.trim());
        return getJson(UApiConstants.FOOD_RECIPE_DETAIL, form).toBean(RecipeDetailVo.class);
    }

    @Override
    public IngredientSearchVo searchIngredient(String keyword, Integer page) {
        if (StringUtils.isBlank(keyword)) {
            throw new ServiceException("食材搜索关键词不能为空");
        }
        if (keyword.trim().length() > 64) {
            throw new ServiceException("食材搜索关键词不能超过 64 个字符");
        }
        Map<String, Object> form = new HashMap<>(2);
        form.put("keyword", keyword.trim());
        if (page != null) {
            if (page < 1 || page > 100) {
                throw new ServiceException("食材搜索页码需在 1-100 之间");
            }
            form.put("page", page);
        }
        return getJson(UApiConstants.FOOD_INGREDIENT, form).toBean(IngredientSearchVo.class);
    }

    @Override
    public IngredientDetailVo getIngredientDetail(String name, String code) {
        boolean hasName = StringUtils.isNotBlank(name);
        boolean hasCode = StringUtils.isNotBlank(code);
        if (!hasName && !hasCode) {
            throw new ServiceException("食材详情请至少提供 name 或 code");
        }
        Map<String, Object> form = new HashMap<>(2);
        // 文档约定：同时传时以 code 为准；仍一并透传 name 便于排查
        if (hasCode) {
            form.put("code", code.trim());
        }
        if (hasName) {
            form.put("name", name.trim());
        }
        return getJson(UApiConstants.FOOD_INGREDIENT_DETAIL, form).toBean(IngredientDetailVo.class);
    }

    /**
     * 首页弱依赖调用：超时/业务失败只记日志并返回 null，避免拖垮定时任务。
     */
    private <T> T softCall(String action, Supplier<T> supplier) {
        try {
            return supplier.get();
        } catch (ServiceException e) {
            log.warn("UApi {} 调用失败: {}", action, e.getMessage());
            return null;
        } catch (Exception e) {
            log.warn("UApi {} 调用异常: {}", action, e.getMessage());
            return null;
        }
    }

    private JSONObject getJson(String url, Map<String, Object> form) {
        HttpRequest request = HttpUtil.createGet(url).timeout(UApiConstants.TIMEOUT_MS);
        applyAuth(request);
        if (form != null && !form.isEmpty()) {
            request.form(form);
        }
        return execute(request, url);
    }

    private JSONObject postJson(String url, String jsonBody) {
        HttpRequest request = HttpUtil.createPost(url)
            .timeout(UApiConstants.TIMEOUT_MS)
            .body(jsonBody, "application/json");
        applyAuth(request);
        return execute(request, url);
    }

    private void applyAuth(HttpRequest request) {
        if (StringUtils.isBlank(apiKey)) {
            throw new ServiceException("未配置 uapi.apiKey，无法调用 UApi");
        }
        request.bearerAuth(apiKey.trim());
    }

    private JSONObject execute(HttpRequest request, String url) {
        try (HttpResponse response = request.execute()) {
            String body = response.body();
            if (StringUtils.isBlank(body)) {
                throw new ServiceException("UApi 响应为空: " + shortUrl(url));
            }
            if (!JSONUtil.isTypeJSON(body)) {
                throw new ServiceException("UApi 返回非 JSON: " + shortUrl(url) + ", status=" + response.getStatus());
            }
            JSONObject json = JSONUtil.parseObj(body);
            if (!response.isOk()) {
                throw new ServiceException(resolveErrorMessage(json, response.getStatus(), url));
            }
            return json;
        } catch (ServiceException e) {
            throw e;
        } catch (HttpException e) {
            log.error("UApi 请求超时或网络异常: {}", shortUrl(url), e);
            throw new ServiceException("UApi 请求超时或网络异常: " + shortUrl(url));
        } catch (Exception e) {
            log.error("UApi 请求失败: {}", shortUrl(url), e);
            throw new ServiceException("UApi 请求失败: " + shortUrl(url));
        }
    }

    private String resolveErrorMessage(JSONObject json, int status, String url) {
        String message = json.getStr("message");
        if (StringUtils.isNotBlank(message)) {
            return message;
        }
        Object code = json.get("code");
        return "UApi 调用失败: " + shortUrl(url) + ", status=" + status
            + (code != null ? ", code=" + code : "");
    }

    private String shortUrl(String url) {
        if (url == null) {
            return "";
        }
        int idx = url.indexOf("/api/");
        return idx >= 0 ? url.substring(idx) : url;
    }
}
