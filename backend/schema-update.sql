-- 数据库更新脚本
-- 在原有表基础上添加新字段和新表

-- 1. 更新 user 表，添加角色和状态字段
ALTER TABLE user ADD COLUMN role INT DEFAULT 0 COMMENT '角色：0-普通用户，1-实验室管理员，2-超级管理员';
ALTER TABLE user ADD COLUMN status INT DEFAULT 1 COMMENT '账号状态：0-禁用，1-正常';

-- 2. 更新 lab 表，添加容量字段
ALTER TABLE lab ADD COLUMN capacity INT COMMENT '实验室容量';

-- 3. 创建 message 表（用户留言板）
CREATE TABLE IF NOT EXISTS message (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT COMMENT '留言用户ID',
    lab_id BIGINT COMMENT '关联实验室ID',
    device_id BIGINT COMMENT '关联设备ID',
    content TEXT NOT NULL COMMENT '留言内容',
    status INT DEFAULT 0 COMMENT '状态：0-未回复，1-已回复',
    reply TEXT COMMENT '管理员回复',
    reply_time DATETIME COMMENT '回复时间',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_user_id (user_id),
    INDEX idx_lab_id (lab_id),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户留言表';

-- 4. 创建 announcement 表（公告）
CREATE TABLE IF NOT EXISTS announcement (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    title VARCHAR(200) NOT NULL COMMENT '公告标题',
    content TEXT NOT NULL COMMENT '公告内容',
    status INT DEFAULT 1 COMMENT '状态：0-草稿，1-已发布，2-已下线',
    create_by BIGINT COMMENT '创建人ID',
    publish_time DATETIME COMMENT '发布时间',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_status (status),
    INDEX idx_publish_time (publish_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='公告表';

-- 5. 可选：为 reservation 表添加审核备注字段
-- ALTER TABLE reservation ADD COLUMN remark VARCHAR(500) COMMENT '审核备注';
