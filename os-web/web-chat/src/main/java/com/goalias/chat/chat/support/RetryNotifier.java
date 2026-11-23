package com.goalias.chat.chat.support;

import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 失败回调通知器：基于「客户端原始 SseEmitter」绑定回调。
 * <p>
 * 计费等包装 emitter 若实现 {@link ClientSseEmitter}，查找时会解包到同一原始实例，
 * 避免 RetryNotifier 与 BillingSseEmitter 身份错位导致重试失效。
 */
public final class RetryNotifier {

    private static final Map<Integer, Runnable> FAILURE_CALLBACKS = new ConcurrentHashMap<>();

    /**
     * 解析用于绑定/查找回调的键对象：包装 emitter 解包到客户端原始实例。
     */
    public static Object resolveKeyObject(Object emitterLike) {
        Object current = emitterLike;
        // 防御性解包，避免多层包装或错误自引用导致死循环
        for (int i = 0; i < 8 && current instanceof ClientSseEmitter wrapping; i++) {
            SseEmitter client = wrapping.getClientEmitter();
            if (client == null || client == current) {
                break;
            }
            current = client;
        }
        return current;
    }

    private static int keyOf(Object obj) {
        return System.identityHashCode(resolveKeyObject(obj));
    }

    public static void setFailureCallback(Object emitterLike, Runnable callback) {
        if (emitterLike == null || callback == null) {
            return;
        }
        FAILURE_CALLBACKS.put(keyOf(emitterLike), callback);
    }

    public static void clear(Object emitterLike) {
        if (emitterLike == null) {
            return;
        }
        FAILURE_CALLBACKS.remove(keyOf(emitterLike));
    }

    public static void notifyFailure(Object emitterLike) {
        if (emitterLike == null) {
            return;
        }
        Runnable cb = FAILURE_CALLBACKS.get(keyOf(emitterLike));
        if (Objects.nonNull(cb)) {
            cb.run();
        }
    }

    public static boolean hasCallback(Object emitterLike) {
        if (emitterLike == null) {
            return false;
        }
        return FAILURE_CALLBACKS.containsKey(keyOf(emitterLike));
    }
}
