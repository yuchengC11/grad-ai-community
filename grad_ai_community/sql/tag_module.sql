-- ============================================================
-- 话题标签模块（分类 tab + 预设 # 标签）
-- 用法：在 gradaicommunity 库中执行本脚本，可重复执行
-- ============================================================

USE gradaicommunity;

-- ---------------- 标签库（实体 Tag） ----------------
CREATE TABLE IF NOT EXISTS tag (
  id          BIGINT      NOT NULL AUTO_INCREMENT,
  name        VARCHAR(32) NOT NULL COMMENT '标签名，不含 #',
  category_id BIGINT      NOT NULL COMMENT '所属一级分类 id',
  use_count   INT         DEFAULT 0 COMMENT '被使用次数',
  sort        INT         DEFAULT 0 COMMENT '排序',
  status      VARCHAR(16) DEFAULT 'NORMAL' COMMENT 'NORMAL-正常，DISABLED-停用',
  create_time DATETIME    DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_name_category (name, category_id),
  KEY idx_category (category_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='话题标签表';

-- ---------------- 帖子-标签关联（实体 PostTag） ----------------
CREATE TABLE IF NOT EXISTS post_tag (
  id          BIGINT   NOT NULL AUTO_INCREMENT,
  post_id     BIGINT   NOT NULL COMMENT '帖子 id',
  tag_id      BIGINT   NOT NULL COMMENT '标签 id',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_post_tag (post_id, tag_id),
  KEY idx_tag (tag_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='帖子-话题关联表';

-- ---------------- 预设标签 ----------------
-- 一级分类 id：10-找工作，11-考研，12-考公考编
INSERT IGNORE INTO tag (name, category_id, sort) VALUES
('秋招', 10, 1), ('春招', 10, 2), ('简历', 10, 3), ('面经', 10, 4),
('实习', 10, 5), ('内推', 10, 6), ('Offer选择', 10, 7), ('国企央企', 10, 8), ('大厂', 10, 9),
('择校', 11, 1), ('408', 11, 2),
('数学一', 11, 3), ('数学二', 11, 4), ('数学三', 11, 5),
('英语一', 11, 6), ('英语二', 11, 7),
('复试', 11, 8), ('调剂', 11, 9), ('专业课', 11, 10), ('报录比', 11, 11), ('保研', 11, 12),
('国考', 12, 1), ('省考', 12, 2), ('事业单位', 12, 3), ('选调', 12, 4),
('行测', 12, 5), ('申论', 12, 6), ('面试', 12, 7), ('军队文职', 12, 8), ('三支一扶', 12, 9);
