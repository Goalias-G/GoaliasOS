package com.goalias.system.domain.event;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 登录事件
 * <p>
 * 不要携带 {@code HttpServletRequest}：异步监听时 Tomcat 可能已回收 request，
 * 继续读 header 会出现空值、串请求或落到内网/代理地址。
 *
 * @author Goalias
 */
@Data
public class LogininforEvent implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用户账号
     */
    private String username;

    /**
     * 登录状态 0成功 1失败
     */
    private String status;

    /**
     * 提示消息
     */
    private String message;

    /**
     * 客户端真实 IP（发布事件前同步解析）
     */
    private String clientIp;

    /**
     * User-Agent（发布事件前同步读取）
     */
    private String userAgent;

    /**
     * 其他参数
     */
    private Object[] args;

}
