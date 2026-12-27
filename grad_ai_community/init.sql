-- ============================================================
-- 毕业生 AI 互助社区 · 完整数据库初始化脚本
-- 适用版本：MySQL 8.0+（本地验证环境 MySQL 9.5.0）
-- 用法（只需执行一次）：
--   mysql -u root -p --default-character-set=utf8mb4 < init.sql
-- 特点：
--   1. 与后端 pojo 实体（15 个）和 Mapper 自定义 SQL 逐字段对齐
--   2. 建表使用 IF NOT EXISTS、基础数据使用 INSERT IGNORE，可重复执行
--   3. 包含 16 张表 + 分类/标签/公告种子数据 + 默认管理员账号
-- ============================================================

CREATE DATABASE IF NOT EXISTS gradaicommunity
  DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

USE gradaicommunity;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ------------------------------------------------------------
-- 1. 用户表（实体 SysUser）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `sys_user` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '用户主键',
  `username` varchar(50) NOT NULL COMMENT '登录账号',
  `password` varchar(100) NOT NULL COMMENT '加密后的密码',
  `nickname` varchar(50) NOT NULL COMMENT '昵称',
  `school` varchar(100) DEFAULT NULL COMMENT '学校',
  `major` varchar(100) DEFAULT NULL COMMENT '专业',
  `student_no` varchar(20) DEFAULT NULL COMMENT '学号',
  `verify_status` varchar(16) NOT NULL DEFAULT 'UNVERIFIED' COMMENT '学生认证状态：UNVERIFIED-未认证，VERIFIED-已认证',
  `credit_score` int NOT NULL DEFAULT '100' COMMENT '信用积分',
  `avatar` varchar(255) DEFAULT '' COMMENT '头像地址',
  `interest_tag` tinyint DEFAULT NULL COMMENT '默认兴趣方向：1就业 2考研 3考公',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `role` varchar(20) NOT NULL DEFAULT 'USER' COMMENT '角色：USER-普通用户，ADMIN-管理员',
  `status` varchar(20) NOT NULL DEFAULT 'NORMAL' COMMENT '状态：NORMAL-正常，BANNED-封禁',
  PRIMARY KEY (`id`),
  UNIQUE KEY `username` (`username`),
  UNIQUE KEY `uk_sys_user_student_no` (`student_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户表';

-- ------------------------------------------------------------
-- 2. 帖子表（实体 Post；nickname 为历史遗留列，实体已用 @TableField(exist=false) 忽略）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `sys_post` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `title` varchar(200) NOT NULL COMMENT '标题',
  `content` text COMMENT '正文',
  `category_id` bigint DEFAULT NULL COMMENT '分类ID',
  `user_id` bigint DEFAULT NULL COMMENT '发布用户ID',
  `view_count` int DEFAULT '0' COMMENT '浏览量',
  `nickname` varchar(50) DEFAULT NULL COMMENT '发布人昵称（历史遗留列）',
  `like_count` int DEFAULT '0' COMMENT '点赞数',
  `comment_count` int DEFAULT '0' COMMENT '评论数',
  `cover_image` varchar(255) DEFAULT NULL COMMENT '封面图URL',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='帖子表';

-- ------------------------------------------------------------
-- 3. 分类表（实体 Category，sortOrder 通过 @TableField("sort") 映射 sort）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `category` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '分类id',
  `parent_id` bigint DEFAULT '0' COMMENT '父分类id，0为一级板块',
  `name` varchar(50) NOT NULL COMMENT '分类名称',
  `sort` int DEFAULT '0' COMMENT '排序权重',
  `status` tinyint DEFAULT '1' COMMENT '1启用 0禁用',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='帖子分类表';

-- ------------------------------------------------------------
-- 4. 话题标签表（实体 Tag）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `tag` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(32) NOT NULL COMMENT '标签名，不含 #',
  `category_id` bigint NOT NULL COMMENT '所属一级分类 id',
  `use_count` int DEFAULT '0' COMMENT '被使用次数',
  `sort` int DEFAULT '0' COMMENT '排序',
  `status` varchar(16) DEFAULT 'NORMAL' COMMENT 'NORMAL-正常，DISABLED-停用',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_name_category` (`name`,`category_id`),
  KEY `idx_category` (`category_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='话题标签表';

-- ------------------------------------------------------------
-- 5. 评论表（实体 Comment，parent_id 为楼中楼预留字段）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `comment` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '评论id',
  `post_id` bigint NOT NULL COMMENT '关联帖子id',
  `user_id` bigint NOT NULL COMMENT '评论用户id',
  `parent_id` bigint DEFAULT '0' COMMENT '父评论id，0代表一级评论',
  `content` varchar(1000) NOT NULL COMMENT '评论内容',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `user_id` (`user_id`),
  KEY `comment_ibfk_1` (`post_id`),
  CONSTRAINT `comment_ibfk_1` FOREIGN KEY (`post_id`) REFERENCES `sys_post` (`id`),
  CONSTRAINT `comment_ibfk_2` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='评论表';

-- ------------------------------------------------------------
-- 6. 帖子图片表（实体 PostImage，最多 5 张）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `post_image` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `post_id` bigint NOT NULL,
  `url` varchar(500) NOT NULL,
  `sort` int NOT NULL DEFAULT '0',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_post` (`post_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='帖子图片（最多5张）';

-- ------------------------------------------------------------
-- 7. 帖子点赞表（实体 PostLike）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `post_like` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `post_id` bigint NOT NULL COMMENT '帖子id',
  `user_id` bigint NOT NULL COMMENT '点赞用户id',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_post_user` (`post_id`,`user_id`),
  KEY `user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='帖子点赞记录表';

-- ------------------------------------------------------------
-- 8. 帖子-话题关联表（实体 PostTag）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `post_tag` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `post_id` bigint NOT NULL COMMENT '帖子 id',
  `tag_id` bigint NOT NULL COMMENT '标签 id',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_post_tag` (`post_id`,`tag_id`),
  KEY `idx_tag` (`tag_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='帖子-话题关联表';

-- ------------------------------------------------------------
-- 9. 收藏表（实体 Favorite）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `sys_favorite` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `post_id` bigint NOT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_post` (`user_id`,`post_id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_post_id` (`post_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='帖子收藏表';

-- ------------------------------------------------------------
-- 10. 私信表（实体 PrivateMessage）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `private_message` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `from_user_id` bigint NOT NULL COMMENT '发送者ID',
  `to_user_id` bigint NOT NULL COMMENT '接收者ID',
  `content` text NOT NULL COMMENT '消息内容',
  `is_read` tinyint DEFAULT '0' COMMENT '0-未读 1-已读',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_from_to` (`from_user_id`,`to_user_id`),
  KEY `idx_to_user` (`to_user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='私信表';

-- ------------------------------------------------------------
-- 11. 系统消息表（实体 SysMessage）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `sys_message` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '消息ID',
  `user_id` bigint DEFAULT NULL COMMENT '接收用户ID',
  `from_user_id` bigint DEFAULT NULL COMMENT '发送用户ID',
  `from_nickname` varchar(50) DEFAULT NULL COMMENT '发送人昵称',
  `content` varchar(500) DEFAULT NULL COMMENT '消息内容',
  `type` int DEFAULT '1' COMMENT '消息类型 1系统 2评论 3点赞',
  `is_read` int DEFAULT '0' COMMENT '是否已读 0未读 1已读',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='消息表';

-- ------------------------------------------------------------
-- 12. 举报表（实体 Report）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `report` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `reporter_id` bigint NOT NULL COMMENT '举报人 id',
  `target_type` varchar(20) NOT NULL COMMENT 'POST / COMMENT',
  `target_id` bigint NOT NULL COMMENT '帖子或评论 id',
  `target_user_id` bigint DEFAULT NULL COMMENT '被举报内容作者 id（冗余，便于管理）',
  `reason` varchar(200) NOT NULL COMMENT '举报原因',
  `detail` varchar(500) DEFAULT NULL COMMENT '补充说明',
  `status` varchar(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING / RESOLVED / DISMISSED',
  `handle_remark` varchar(300) DEFAULT NULL COMMENT '处理备注',
  `handle_time` datetime DEFAULT NULL COMMENT '处理时间',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_reporter_target` (`reporter_id`,`target_type`,`target_id`),
  KEY `idx_status_time` (`status`,`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='举报记录';

-- ------------------------------------------------------------
-- 13. 社区公告（实体 Announcement）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `announcement` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `title` varchar(120) NOT NULL COMMENT '公告标题',
  `content` varchar(1000) NOT NULL COMMENT '公告内容',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '1-展示 0-隐藏',
  `sort` int NOT NULL DEFAULT '0' COMMENT '排序，越小越靠前',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_status_sort` (`status`,`sort`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='社区公告';

-- ------------------------------------------------------------
-- 14. 首页轮播图（实体 Banner）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `banner` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `title` varchar(100) DEFAULT NULL COMMENT '标题',
  `image_url` varchar(500) NOT NULL COMMENT '图片地址',
  `link_url` varchar(500) DEFAULT NULL COMMENT '跳转地址（站内路径或完整 URL）',
  `category_id` bigint DEFAULT NULL COMMENT '投放位置：NULL/0-首页，10-找工作，11-考研，12-考公考编',
  `sort` int NOT NULL DEFAULT '0' COMMENT '排序，越小越靠前',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '1-启用 0-停用',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_status_sort` (`status`,`sort`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='首页轮播图';

-- ------------------------------------------------------------
-- 15. 招聘信息（实体 JobPosting）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `job_posting` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `company` varchar(100) NOT NULL COMMENT '公司名称',
  `position` varchar(100) NOT NULL COMMENT '岗位名称',
  `salary` varchar(50) DEFAULT NULL COMMENT '薪资范围',
  `location` varchar(100) DEFAULT NULL COMMENT '工作地点',
  `description` text COMMENT '岗位描述',
  `source_url` varchar(500) DEFAULT NULL COMMENT '原文/投递链接',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '1-发布 0-下线',
  `sort` int NOT NULL DEFAULT '0' COMMENT '排序，越小越靠前',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_status_time` (`status`,`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='招聘信息';

-- ------------------------------------------------------------
-- 16. 好友关系表（实体与接口均未使用，保留与现库一致）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `friend` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL COMMENT '用户ID（发起方）',
  `friend_id` bigint NOT NULL COMMENT '好友ID（接收方）',
  `status` tinyint DEFAULT '0' COMMENT '状态: 0-待确认, 1-已同意, 2-已拒绝',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_friend` (`user_id`,`friend_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='好友关系表';

SET FOREIGN_KEY_CHECKS = 1;

-- ============================================================
-- 基础数据（INSERT IGNORE，重复执行不会覆盖或报错）
-- ============================================================

-- 分类（3 个一级板块 + 9 个二级分类，与前端首页 Tab 对应）
INSERT IGNORE INTO `category` (`id`, `parent_id`, `name`, `sort`, `status`, `create_time`) VALUES (1,10,'内推信息',1,1,NOW());
INSERT IGNORE INTO `category` (`id`, `parent_id`, `name`, `sort`, `status`, `create_time`) VALUES (2,10,'实习资讯',2,1,NOW());
INSERT IGNORE INTO `category` (`id`, `parent_id`, `name`, `sort`, `status`, `create_time`) VALUES (3,10,'面试经验',3,1,NOW());
INSERT IGNORE INTO `category` (`id`, `parent_id`, `name`, `sort`, `status`, `create_time`) VALUES (4,11,'备考经验',1,1,NOW());
INSERT IGNORE INTO `category` (`id`, `parent_id`, `name`, `sort`, `status`, `create_time`) VALUES (5,11,'复习资料',2,1,NOW());
INSERT IGNORE INTO `category` (`id`, `parent_id`, `name`, `sort`, `status`, `create_time`) VALUES (6,11,'复试调剂',3,1,NOW());
INSERT IGNORE INTO `category` (`id`, `parent_id`, `name`, `sort`, `status`, `create_time`) VALUES (7,12,'岗位报考',1,1,NOW());
INSERT IGNORE INTO `category` (`id`, `parent_id`, `name`, `sort`, `status`, `create_time`) VALUES (8,12,'笔试备考',2,1,NOW());
INSERT IGNORE INTO `category` (`id`, `parent_id`, `name`, `sort`, `status`, `create_time`) VALUES (9,12,'面试心得',3,1,NOW());
INSERT IGNORE INTO `category` (`id`, `parent_id`, `name`, `sort`, `status`, `create_time`) VALUES (10,0,'就业',1,1,NOW());
INSERT IGNORE INTO `category` (`id`, `parent_id`, `name`, `sort`, `status`, `create_time`) VALUES (11,0,'考研',2,1,NOW());
INSERT IGNORE INTO `category` (`id`, `parent_id`, `name`, `sort`, `status`, `create_time`) VALUES (12,0,'考公考编',3,1,NOW());

-- 话题标签（按一级板块归属：10-就业 / 11-考研 / 12-考公考编）
INSERT IGNORE INTO `tag` (`id`, `name`, `category_id`, `use_count`, `sort`, `status`, `create_time`) VALUES (1,'秋招',10,0,1,'NORMAL',NOW());
INSERT IGNORE INTO `tag` (`id`, `name`, `category_id`, `use_count`, `sort`, `status`, `create_time`) VALUES (2,'春招',10,0,2,'NORMAL',NOW());
INSERT IGNORE INTO `tag` (`id`, `name`, `category_id`, `use_count`, `sort`, `status`, `create_time`) VALUES (3,'简历',10,0,3,'NORMAL',NOW());
INSERT IGNORE INTO `tag` (`id`, `name`, `category_id`, `use_count`, `sort`, `status`, `create_time`) VALUES (4,'面经',10,0,4,'NORMAL',NOW());
INSERT IGNORE INTO `tag` (`id`, `name`, `category_id`, `use_count`, `sort`, `status`, `create_time`) VALUES (5,'实习',10,1,5,'NORMAL',NOW());
INSERT IGNORE INTO `tag` (`id`, `name`, `category_id`, `use_count`, `sort`, `status`, `create_time`) VALUES (6,'内推',10,0,6,'NORMAL',NOW());
INSERT IGNORE INTO `tag` (`id`, `name`, `category_id`, `use_count`, `sort`, `status`, `create_time`) VALUES (7,'Offer选择',10,0,7,'NORMAL',NOW());
INSERT IGNORE INTO `tag` (`id`, `name`, `category_id`, `use_count`, `sort`, `status`, `create_time`) VALUES (8,'国企央企',10,0,8,'NORMAL',NOW());
INSERT IGNORE INTO `tag` (`id`, `name`, `category_id`, `use_count`, `sort`, `status`, `create_time`) VALUES (9,'大厂',10,0,9,'NORMAL',NOW());
INSERT IGNORE INTO `tag` (`id`, `name`, `category_id`, `use_count`, `sort`, `status`, `create_time`) VALUES (19,'国考',12,0,1,'NORMAL',NOW());
INSERT IGNORE INTO `tag` (`id`, `name`, `category_id`, `use_count`, `sort`, `status`, `create_time`) VALUES (20,'省考',12,0,2,'NORMAL',NOW());
INSERT IGNORE INTO `tag` (`id`, `name`, `category_id`, `use_count`, `sort`, `status`, `create_time`) VALUES (21,'事业单位',12,0,3,'NORMAL',NOW());
INSERT IGNORE INTO `tag` (`id`, `name`, `category_id`, `use_count`, `sort`, `status`, `create_time`) VALUES (22,'选调',12,0,4,'NORMAL',NOW());
INSERT IGNORE INTO `tag` (`id`, `name`, `category_id`, `use_count`, `sort`, `status`, `create_time`) VALUES (23,'行测',12,0,5,'NORMAL',NOW());
INSERT IGNORE INTO `tag` (`id`, `name`, `category_id`, `use_count`, `sort`, `status`, `create_time`) VALUES (24,'申论',12,0,6,'NORMAL',NOW());
INSERT IGNORE INTO `tag` (`id`, `name`, `category_id`, `use_count`, `sort`, `status`, `create_time`) VALUES (25,'面试',12,0,7,'NORMAL',NOW());
INSERT IGNORE INTO `tag` (`id`, `name`, `category_id`, `use_count`, `sort`, `status`, `create_time`) VALUES (26,'军队文职',12,0,8,'NORMAL',NOW());
INSERT IGNORE INTO `tag` (`id`, `name`, `category_id`, `use_count`, `sort`, `status`, `create_time`) VALUES (27,'三支一扶',12,0,9,'NORMAL',NOW());
INSERT IGNORE INTO `tag` (`id`, `name`, `category_id`, `use_count`, `sort`, `status`, `create_time`) VALUES (28,'择校',11,0,1,'NORMAL',NOW());
INSERT IGNORE INTO `tag` (`id`, `name`, `category_id`, `use_count`, `sort`, `status`, `create_time`) VALUES (29,'408',11,2,2,'NORMAL',NOW());
INSERT IGNORE INTO `tag` (`id`, `name`, `category_id`, `use_count`, `sort`, `status`, `create_time`) VALUES (30,'数学一',11,2,3,'NORMAL',NOW());
INSERT IGNORE INTO `tag` (`id`, `name`, `category_id`, `use_count`, `sort`, `status`, `create_time`) VALUES (31,'数学二',11,0,4,'NORMAL',NOW());
INSERT IGNORE INTO `tag` (`id`, `name`, `category_id`, `use_count`, `sort`, `status`, `create_time`) VALUES (32,'数学三',11,0,5,'NORMAL',NOW());
INSERT IGNORE INTO `tag` (`id`, `name`, `category_id`, `use_count`, `sort`, `status`, `create_time`) VALUES (33,'英语一',11,2,6,'NORMAL',NOW());
INSERT IGNORE INTO `tag` (`id`, `name`, `category_id`, `use_count`, `sort`, `status`, `create_time`) VALUES (34,'英语二',11,0,7,'NORMAL',NOW());
INSERT IGNORE INTO `tag` (`id`, `name`, `category_id`, `use_count`, `sort`, `status`, `create_time`) VALUES (35,'复试',11,0,8,'NORMAL',NOW());
INSERT IGNORE INTO `tag` (`id`, `name`, `category_id`, `use_count`, `sort`, `status`, `create_time`) VALUES (36,'调剂',11,0,9,'NORMAL',NOW());
INSERT IGNORE INTO `tag` (`id`, `name`, `category_id`, `use_count`, `sort`, `status`, `create_time`) VALUES (37,'专业课',11,0,10,'NORMAL',NOW());
INSERT IGNORE INTO `tag` (`id`, `name`, `category_id`, `use_count`, `sort`, `status`, `create_time`) VALUES (38,'报录比',11,0,11,'NORMAL',NOW());
INSERT IGNORE INTO `tag` (`id`, `name`, `category_id`, `use_count`, `sort`, `status`, `create_time`) VALUES (39,'保研',11,0,12,'NORMAL',NOW());
INSERT IGNORE INTO `tag` (`id`, `name`, `category_id`, `use_count`, `sort`, `status`, `create_time`) VALUES (58,'华南理工',11,0,999,'NORMAL',NOW());

-- 社区公告
INSERT IGNORE INTO `announcement` (`id`, `title`, `content`, `status`, `sort`, `create_time`, `update_time`)
VALUES (1, '欢迎来到毕业生互助社区',
        '这里可以分享求职、考研、考公经验，也可以向 AI 学长学姐提问。请友善交流，严禁广告与人身攻击。',
        1, 0, NOW(), NOW());

-- 默认管理员账号：admin / Admin@123456（首次登录后请立即修改密码）
INSERT IGNORE INTO `sys_user` (`username`, `password`, `nickname`, `school`, `major`, `verify_status`, `credit_score`, `avatar`, `role`, `status`, `create_time`, `update_time`)
VALUES ('admin', '$2a$10$F.bzqVSJjSEnUAQ3rh0DKO42QmwNOlH/7Cjc1wnruy/hLcAdXD7Nq', '管理员', NULL, NULL, 'VERIFIED', 100, '', 'ADMIN', 'NORMAL', NOW(), NOW());
