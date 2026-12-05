-- ============================================================
-- 社区运营内容模块：公告 / 轮播图 / 招聘信息 / 举报
-- 用法：mysql -uroot -p gradaicommunity < content_module.sql
-- ============================================================

USE gradaicommunity;

-- ---------------- 社区公告 ----------------
CREATE TABLE IF NOT EXISTS announcement (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  title       VARCHAR(120) NOT NULL COMMENT '公告标题',
  content     VARCHAR(1000) NOT NULL COMMENT '公告内容',
  status      TINYINT      NOT NULL DEFAULT 1 COMMENT '1-展示 0-隐藏',
  sort        INT          NOT NULL DEFAULT 0 COMMENT '排序，越小越靠前',
  create_time DATETIME     DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_status_sort (status, sort)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='社区公告';

-- ---------------- 首页轮播图 ----------------
CREATE TABLE IF NOT EXISTS banner (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  title       VARCHAR(100)          COMMENT '标题',
  image_url   VARCHAR(500) NOT NULL COMMENT '图片地址',
  link_url    VARCHAR(500)          COMMENT '跳转地址（站内路径或完整 URL）',
  category_id BIGINT                COMMENT '投放位置：NULL/0-首页，10-找工作，11-考研，12-考公考编',
  sort        INT          NOT NULL DEFAULT 0 COMMENT '排序，越小越靠前',
  status      TINYINT      NOT NULL DEFAULT 1 COMMENT '1-启用 0-停用',
  create_time DATETIME     DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_status_sort (status, sort)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='首页轮播图';

-- ---------------- 招聘信息（管理员手动发布） ----------------
CREATE TABLE IF NOT EXISTS job_posting (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  company     VARCHAR(100) NOT NULL COMMENT '公司名称',
  position    VARCHAR(100) NOT NULL COMMENT '岗位名称',
  salary      VARCHAR(50)           COMMENT '薪资范围',
  location    VARCHAR(100)          COMMENT '工作地点',
  description TEXT                  COMMENT '岗位描述',
  source_url  VARCHAR(500)          COMMENT '原文/投递链接',
  status      TINYINT      NOT NULL DEFAULT 1 COMMENT '1-发布 0-下线',
  sort        INT          NOT NULL DEFAULT 0 COMMENT '排序，越小越靠前',
  create_time DATETIME     DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_status_time (status, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='招聘信息';

-- ---------------- 举报 ----------------
CREATE TABLE IF NOT EXISTS report (
  id             BIGINT      NOT NULL AUTO_INCREMENT,
  reporter_id    BIGINT      NOT NULL COMMENT '举报人 id',
  target_type    VARCHAR(20) NOT NULL COMMENT 'POST / COMMENT',
  target_id      BIGINT      NOT NULL COMMENT '帖子或评论 id',
  target_user_id BIGINT               COMMENT '被举报内容作者 id（冗余，便于管理）',
  reason         VARCHAR(200) NOT NULL COMMENT '举报原因',
  detail         VARCHAR(500)         COMMENT '补充说明',
  status         VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING / RESOLVED / DISMISSED',
  handle_remark  VARCHAR(300)         COMMENT '处理备注',
  handle_time    DATETIME             COMMENT '处理时间',
  create_time    DATETIME    DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_reporter_target (reporter_id, target_type, target_id),
  KEY idx_status_time (status, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='举报记录';
