package com.goalias.common.core.utils.ip;


import cn.hutool.http.HttpResponse;
import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONObject;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.util.Objects;

/**
 * @author Goalias
 */
@Slf4j
public class IpUtils {

    private static final String UNKNOWN = "unknown";

    /**
     * 获取客户端真实 IP。
     * <p>
     * 优先 Cloudflare / Nginx 可信头，避免从可伪造的 XFF 链首取到代理地址。
     */
    public static String getClientIP(HttpServletRequest request) {
        if (request == null) {
            return UNKNOWN;
        }
        String ip = firstValidIp(request.getHeader("CF-Connecting-IP"));
        if (ip != null) {
            return ip;
        }
        // Cloudflare Enterprise
        ip = firstValidIp(request.getHeader("True-Client-IP"));
        if (ip != null) {
            return ip;
        }
        ip = firstValidIp(request.getHeader("X-Real-IP"));
        if (ip != null) {
            return ip;
        }
        // Nginx 已将 XFF 覆写为单一可信 IP 时可用；多值时仍取第一个有效值
        ip = firstValidIp(request.getHeader("X-Forwarded-For"));
        if (ip != null) {
            return ip;
        }
        ip = firstValidIp(request.getRemoteAddr());
        return ip != null ? ip : UNKNOWN;
    }

    private static String firstValidIp(String value) {
        if (!StringUtils.hasText(value) || UNKNOWN.equalsIgnoreCase(value.trim())) {
            return null;
        }
        // 多级代理时可能是 "ip1, ip2"
        for (String part : value.split(",")) {
            String candidate = part.trim();
            if (StringUtils.hasText(candidate) && !UNKNOWN.equalsIgnoreCase(candidate)) {
                return candidate;
            }
        }
        return null;
    }

    /**
     * 根据IP地址获取城市
     */
    public static String getCityInfo(String ip) {
        if (!StringUtils.hasText(ip)) {
            return UNKNOWN;
        }
        if (ip.equals("127.0.0.1") || ip.equals("0:0:0:0:0:0:0:1")) {
            return "本机";
        }
        try {
            HttpResponse httpResponse = HttpUtil.createGet("https://opendata.baidu.com/api.php")
                    .form("query", ip)
                    .form("oe", "utf-8")
                    .form("resource_id", "6006").execute();
            JSONObject response = new JSONObject(httpResponse.body());
            if (Objects.nonNull(response.get("data"))) {
                return response.getJSONArray("data").getJSONObject(0).getStr("location");
            }
        } catch (Exception e) {
            log.error("百度 {} 获取城市信息失败", ip, e);
        }
        return UNKNOWN;
    }

}
