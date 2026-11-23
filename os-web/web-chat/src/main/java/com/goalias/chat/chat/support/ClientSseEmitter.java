package com.goalias.chat.chat.support;

import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * 标记可解包到“客户端原始 SseEmitter”的包装器。
 * <p>
 * 重试回调按客户端 emitter 绑定；计费等中间层若再包装一层，
 * 必须实现本接口以便 {@link RetryNotifier} 解析到同一把钥匙。
 */
public interface ClientSseEmitter {

    /**
     * @return 面向浏览器的原始 {@link SseEmitter}（非包装实例）
     */
    SseEmitter getClientEmitter();
}
