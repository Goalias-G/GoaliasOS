-- 会话增量摘要提示词（category=sessionSummary，与 PromptTemplateEnum.SESSION_SUMMARY 对齐）
insert into prompt_template (template_name, template_content, category, priority, remark, create_time)
select '会话增量摘要',
       '你是会话记忆压缩助手。请基于「旧摘要」与「新增对话」生成更新后的滚动摘要。

要求：
1. 保留用户目标、约束、未决问题、关键实体与决策，丢掉寒暄、重复内容和工具调用中间态。
2. 若旧摘要为空，仅根据新增对话生成摘要。
3. 只输出摘要正文，不要标题、Markdown 代码块或解释性前后缀。

【旧摘要】
%s

【新增对话】
%s',
       'sessionSummary',
       1,
       '会话近窗外增量摘要',
       now()
from dual
where not exists (select 1 from prompt_template where category = 'sessionSummary' limit 1);
