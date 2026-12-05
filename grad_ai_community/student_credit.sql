-- 学生认证与信用积分模块：sys_user 扩展字段
-- 执行方式：mysql -uroot -p -D gradaicommunity < student_credit.sql

ALTER TABLE sys_user
    ADD COLUMN student_no VARCHAR(20) NULL COMMENT '学号' AFTER major,
    ADD COLUMN verify_status VARCHAR(16) NOT NULL DEFAULT 'UNVERIFIED'
        COMMENT '学生认证状态：UNVERIFIED-未认证，VERIFIED-已认证' AFTER student_no,
    ADD COLUMN credit_score INT NOT NULL DEFAULT 100 COMMENT '信用积分' AFTER verify_status;

-- 学号唯一（允许为空，MySQL 唯一索引允许多个 NULL）
CREATE UNIQUE INDEX uk_sys_user_student_no ON sys_user (student_no);
