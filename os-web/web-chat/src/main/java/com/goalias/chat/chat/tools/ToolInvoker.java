package com.goalias.chat.chat.tools;

/**
 * 工具执行策略
 *
 * @author Goalias
 */
@FunctionalInterface
public interface ToolInvoker {

    /**
     * 执行工具
     *
     * @param argumentsJson AI 传入的 JSON 参数
     * @param token         当前用户 Sa-Token（可选）
     * @return 执行结果文本
     */
    String invoke(String argumentsJson, String token) throws Exception;
}
