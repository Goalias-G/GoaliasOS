package com.goalias.common.redis.constant;

/**
 * 缓存组名称常量
 * <p>
 * key 格式为 cacheNames#ttl#maxIdleTime#maxSize
 * <p>
 * ttl 过期时间 如果设置为0则不过期 默认为0
 * maxIdleTime 最大空闲时间 根据LRU算法清理空闲数据 如果设置为0则不检测 默认为0
 * maxSize 组最大长度 根据LRU算法清理溢出数据 如果设置为0则无限长 默认为0
 * <p>
 * 例子: test#60s、test#0#60s、test#0#1m#1000、test#1h#0#500
 *
 * @author Goalias
 */
public interface CacheNames {


    /**
     * 在线用户 redis key
     */
    String ONLINE_TOKEN_KEY = "online_tokens:";

    /**
     * 系统配置
     */
    String SYS_CONFIG = "sys_config";

    /**
     * 用户账户
     */
    String SYS_USER = "sys_user";

    /**
     * OSS内容
     */
    String SYS_OSS = "sys_oss";

     /**
     * 知识库信息
     */
    String KNOWLEDGE_INFO = "knowledge_info";

    /**
     * 聊天Token信息
     */
    String CHAT_TOKEN_INPUT = "chat_token_input";

    String CHAT_TOKEN_OUTPUT = "chat_token_output";

    String CHAT_PROMPT = "chat_prompt";

    String CHAT_MODEL = "chat_model";

    String CHAT_USER_CONTEXT = "chat_user_context:";

    /**
     * 会话增量摘要 Redis Hash 前缀，完整 key = 前缀 + sessionId
     */
    String CHAT_SESSION_SUMMARY = "chat_session_summary:";

    /**
     * 会话摘要压缩锁前缀，完整 key = 前缀 + sessionId
     */
    String CHAT_SESSION_SUMMARY_LOCK = "chat_session_summary_lock:";

    /**
     * 首页信息
     */
    String HOME_INFO_NEWS = "home_info:news";
    String HOME_INFO_QUOTE = "home_info:quote";
    String HOME_INFO_AI_RECOMMEND = "home_info:recommend";

    /**
     * 节假日万年历按月缓存前缀，完整 key = 前缀 + YYYY-MM
     */
    String HOLIDAY_CALENDAR_MONTH = "holiday_calendar:month:";

}
