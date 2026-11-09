package com.goalias.system.controller.system;

import com.goalias.common.core.domain.R;
import com.goalias.common.core.domain.model.LoginUser;
import com.goalias.common.core.exception.ServiceException;
import com.goalias.common.core.utils.StringUtils;
import com.goalias.common.redis.constant.CacheNames;
import com.goalias.common.redis.service.RedisService;
import com.goalias.common.satoken.utils.LoginHelper;
import com.goalias.system.domain.vo.AiRecommend;
import com.goalias.system.domain.vo.uapi.HolidayCalendarVo;
import com.goalias.system.domain.vo.uapi.HomeInfoVo;
import com.goalias.system.service.IUApiService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@RestController
@RequiredArgsConstructor
@Slf4j
@RequestMapping("/home")
public class HomeController {

    private final IUApiService uApiService;

    private final RedisService redisService;


    @GetMapping("/info")
    public R<HomeInfoVo> homeInfo() {
        HomeInfoVo homeInfoVo = new HomeInfoVo();

        LoginUser loginUser = LoginHelper.getLoginUser();
        String location = loginUser.getLoginLocation().split(" ")[0];
        if (!Objects.isNull(location) && !"本机".equals(location)) {
            try {
                HomeInfoVo.Weather weather = uApiService.getWeather(location);
                homeInfoVo.setWeather(weather);
            } catch (Exception e) {
                log.error("获取首页天气失败，地址：{}", location, e);
            }

        }

        Map<String, Object> newsMap = redisService.hmGet(CacheNames.HOME_INFO_NEWS);
        List<HomeInfoVo.HotBoard> newsList = new ArrayList<>();
        newsMap.forEach((key, value) -> newsList.add((HomeInfoVo.HotBoard) value));

        AiRecommend aiRecommend = (AiRecommend) redisService.get(CacheNames.HOME_INFO_AI_RECOMMEND);
        if (!LoginHelper.isSuperAdmin() && Objects.nonNull(aiRecommend)) {
            aiRecommend.setLifeAnalysis("只有 Goalias (管理员)才可以进行生活行为分析哦~");
        }

        homeInfoVo.setHotBoards(newsList);
        homeInfoVo.setAiRecommend(aiRecommend);

        return R.ok(homeInfoVo);
    }

    @GetMapping("/translate")
    public R<Object> translate(@RequestParam String text, @RequestParam(defaultValue = "zh-CHS") String toLanguage) {
        return R.ok((Object) uApiService.translate(text, toLanguage));
    }

    /**
     * 节假日与万年历。
     * <p>
     * {@code date}/{@code month}/{@code year} 三选一；首页日历默认传 {@code month=YYYY-MM}。
     * 按月结果缓存 24 小时，减少 UApi 积分消耗。
     */
    @GetMapping("/holiday-calendar")
    public R<HolidayCalendarVo> holidayCalendar(
        @RequestParam(required = false) String date,
        @RequestParam(required = false) String month,
        @RequestParam(required = false) String year) {
        boolean hasDate = StringUtils.isNotBlank(date);
        boolean hasMonth = StringUtils.isNotBlank(month);
        boolean hasYear = StringUtils.isNotBlank(year);
        int provided = (hasDate ? 1 : 0) + (hasMonth ? 1 : 0) + (hasYear ? 1 : 0);
        if (provided != 1) {
            throw new ServiceException("请在 date / month / year 中恰好指定一个");
        }

        if (hasMonth) {
            String cacheKey = CacheNames.HOLIDAY_CALENDAR_MONTH + month.trim();
            Object cached = redisService.get(cacheKey);
            if (cached instanceof HolidayCalendarVo holidayCalendarVo) {
                return R.ok(holidayCalendarVo);
            }
            HolidayCalendarVo vo = uApiService.getHolidayCalendar(null, month.trim(), null);
            if (vo != null) {
                redisService.set(cacheKey, vo, Duration.ofDays(1));
            }
            return R.ok(vo);
        }

        return R.ok(uApiService.getHolidayCalendar(
            hasDate ? date.trim() : null,
            null,
            hasYear ? year.trim() : null));
    }

}
