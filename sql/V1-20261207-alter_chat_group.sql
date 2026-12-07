-- 会话分组：新增 chat_group 表，并为 chat_session 增加 group_id
-- 执行前请确认已备份；可重复执行时需自行判断列/表是否已存在

create table if not exists chat_group
(
    id          bigint auto_increment comment '主键'
        primary key,
    user_id     bigint       not null comment '用户id',
    name        varchar(50)  not null comment '分组名称',
    create_by   bigint       null comment '创建者',
    create_time datetime     null comment '创建时间',
    update_by   bigint       null comment '更新者',
    update_time datetime     null comment '更新时间',
    constraint uk_chat_group_user_name
        unique (user_id, name)
)
    comment '会话分组' collate = utf8mb4_general_ci
                       row_format = DYNAMIC;

create index idx_chat_group_user
    on chat_group (user_id);

-- 为已有库追加 group_id（若列已存在会报错，可忽略）
alter table chat_session
    add column group_id bigint null comment '会话分组id' after archive_status;

create index idx_chat_session_group
    on chat_session (group_id);
