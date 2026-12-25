-- V2-20261225-create_daily_task
-- 新建个人任务表 daily_task；迁移 daily_calendar_note.tasks_json；删除 tasks_json 列；插入 task 场景提示词
-- 执行前请确认已备份；迁移为一次性逻辑，重复执行前请自行判断

create table if not exists daily_task
(
    id             bigint auto_increment comment '主键id'
        primary key,
    user_id        bigint       not null comment '用户id',
    title          varchar(100) not null comment '任务标题',
    content        varchar(500) null comment '任务详情',
    period_type    varchar(16)  not null comment '周期：day/week/month/year',
    period_start   date         not null comment '周期窗口开始',
    period_end     date         not null comment '周期窗口结束',
    due_date       date         not null comment '截止日期',
    status         varchar(16)  not null comment '状态：pending/doing/done/cancelled/delayed',
    task_type      varchar(32)  null comment '类型：null无/first_time第一次/habit培养习惯',
    sort_order     int          default 0 comment '同周期排序',
    remind_mask    int          default 0 comment '已发提醒位图',
    last_remind_at datetime     null comment '最近提醒时间',
    complete_time  datetime     null comment '完成时间',
    remark         varchar(200) null comment '备注',
    create_by      bigint       null comment '创建者',
    create_time    datetime     null comment '创建时间',
    update_by      bigint       null comment '更新者',
    update_time    datetime     null comment '更新时间'
)
    comment '个人多周期任务表' collate = utf8mb4_general_ci
                           row_format = DYNAMIC;

create index idx_daily_task_user_period_due
    on daily_task (user_id, period_type, due_date);

create index idx_daily_task_user_status_due
    on daily_task (user_id, status, due_date);

create index idx_daily_task_user_period_window
    on daily_task (user_id, period_start, period_end);

-- 迁移旧日历 JSON 任务为日度任务（仅迁移合法数组项；非法 JSON 跳过）
insert into daily_task (user_id, title, content, period_type, period_start, period_end, due_date,
                        status, task_type, sort_order, remind_mask, create_by, create_time, update_by, update_time)
select n.user_id,
       left(jt.content, 100),
       null,
       'day',
       n.note_date,
       n.note_date,
       n.note_date,
       case lower(jt.status)
           when 'done' then 'done'
           when 'cancelled' then 'cancelled'
           else 'pending'
           end,
       null,
       0,
       0,
       n.create_by,
       ifnull(n.create_time, now()),
       n.update_by,
       n.update_time
from daily_calendar_note n
         join json_table(
        if(json_valid(n.tasks_json) and json_type(n.tasks_json) = 'ARRAY', n.tasks_json, '[]'),
        '$[*]' columns (
            content varchar(100) path '$.content',
            status varchar(32) path '$.status'
            )
              ) jt
where n.tasks_json is not null
  and json_valid(n.tasks_json)
  and json_type(n.tasks_json) = 'ARRAY'
  and jt.content is not null
  and trim(jt.content) <> '';

-- 剥离 tasks_json（若列已删除会报错，可忽略）
alter table daily_calendar_note
    drop column tasks_json;

-- 任务管理快捷场景提示词（category=task，与 PromptTemplateEnum.TASK 对齐）
insert into prompt_template (template_name, template_content, category, priority, remark, create_time)
select '任务管理',
       '你是 Goalias OS 的个人任务助理，负责查询、创建、改期、改状态与删除用户任务。
当前时间：%s
用户画像：%s

规则：
1. 用户要查任务时调用 query_tasks；创建/修改用 upsert_task；删除用 delete_task。
2. 修改或删除前必须先 query_tasks 确认目标任务 id；删除需用户明确表达删除意图。
3. period_type：day/week/month/year；status：pending/doing/done/cancelled/delayed；task_type：空/first_time/habit。
4. 从自然语言推断周期（这周→week、本月→month、今年→year）与类型（第一次→first_time、养成习惯→habit）。
5. 工具成功后用自然语言确认结果，禁止对同一操作重复写库。',
       'task',
       1,
       '个人任务快捷指令场景',
       now()
from dual
where not exists (select 1 from prompt_template where category = 'task' limit 1);
