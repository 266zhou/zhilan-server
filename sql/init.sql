-- ============================================================
-- 知览本地生活服务平台 - 初始化脚本（阶段1）
-- 执行方式：mysql -uroot -p < init.sql  或  用 Navicat/IDEA 执行
-- ============================================================

CREATE DATABASE IF NOT EXISTS `zhilan` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE `zhilan`;

-- 商家表
DROP TABLE IF EXISTS `shop`;
CREATE TABLE `shop` (
    `id`             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `name`           VARCHAR(64)  NOT NULL COMMENT '商家名称',
    `type`           VARCHAR(32)  NOT NULL COMMENT '类型：美食/休闲娱乐/酒店民宿/丽人/运动健身/生活服务',
    `city`           VARCHAR(32)  DEFAULT NULL COMMENT '城市',
    `address`        VARCHAR(255) DEFAULT NULL COMMENT '详细地址',
    `phone`          VARCHAR(20)  DEFAULT NULL COMMENT '联系电话',
    `business_hours` VARCHAR(64)  DEFAULT NULL COMMENT '营业时间',
    `avg_price`      DECIMAL(10,2) DEFAULT NULL COMMENT '人均价格',
    `score`          DECIMAL(2,1) DEFAULT 5.0 COMMENT '评分(0-5)',
    `sales`          INT          DEFAULT 0 COMMENT '销量',
    `comments`       INT          DEFAULT 0 COMMENT '评论数',
    `images`         VARCHAR(1024) DEFAULT NULL COMMENT '图片URL，逗号分隔',
    `description`    TEXT COMMENT '简介',
    `status`         TINYINT      DEFAULT 1 COMMENT '状态 1营业 0停业',
    `deleted`        TINYINT      DEFAULT 0 COMMENT '逻辑删除 0未删 1已删',
    `create_time`    DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`    DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_type` (`type`),
    KEY `idx_city` (`city`),
    KEY `idx_name` (`name`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '商家表';

-- 秒杀优惠券
DROP TABLE IF EXISTS `seckill_voucher`;
CREATE TABLE `seckill_voucher` (
    `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `shop_id`      BIGINT       NOT NULL COMMENT '所属商家',
    `title`        VARCHAR(64)  NOT NULL COMMENT '券标题',
    `sub_title`    VARCHAR(128) DEFAULT NULL COMMENT '副标题',
    `stock`        INT          NOT NULL DEFAULT 0 COMMENT '库存',
    `begin_time`   DATETIME     NOT NULL COMMENT '秒杀开始时间',
    `end_time`     DATETIME     NOT NULL COMMENT '秒杀结束时间',
    `pay_value`    BIGINT       NOT NULL DEFAULT 0 COMMENT '支付金额（分）',
    `actual_value` BIGINT       NOT NULL DEFAULT 0 COMMENT '抵扣金额（分）',
    `status`       TINYINT      NOT NULL DEFAULT 1 COMMENT '状态 1上架 0下架',
    `create_time`  DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`  DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_shop_id`(`shop_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT  = '秒杀优惠券';

-- 优惠券订单
DROP TABLE IF EXISTS `voucher_order`;
CREATE TABLE `voucher_order` (
    `id`          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`     BIGINT   NOT NULL COMMENT '下单用户',
    `voucher_id`  BIGINT   NOT NULL COMMENT '优惠券id',
    `status`      TINYINT  NOT NULL DEFAULT 1 COMMENT '1未支付 2已支付 3已取消 4已退款',
    `version`     INT      NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    `active_flag` TINYINT  NULL     DEFAULT 1 COMMENT '1=有效订单 NULL=已失效（支持取消后重购）',
    `create_time` DATETIME DEFAULT  CURRENT_TIMESTAMP COMMENT '创建时间',
    `pay_time`    DATETIME DEFAULT  NULL COMMENT '支付时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    -- 三列唯一索引：active_flag=1 占位保证一人一单，NULL 不占位允许取消后重购
    UNIQUE KEY `uk_user_voucher` (`user_id`,`voucher_id`,`active_flag`),
    KEY `idx_voucher_id` (`voucher_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '优惠券订单';

-- 示例数据
INSERT INTO `shop` (`name`, `type`, `city`, `address`, `phone`, `business_hours`, `avg_price`, `score`, `sales`, `comments`, `description`) VALUES
('老王火锅',   '美食',   '杭州', '西湖区文三路100号',  '0571-88880001', '10:00-22:00', 98,  4.8, 1200, 320, '地道川味火锅，麻辣鲜香'),
('星聚咖啡',   '美食',   '杭州', '上城区延安路88号',  '0571-88880002', '08:00-20:00', 35,  4.5, 2100, 500, '精品手冲咖啡与轻食'),
('悦心足道',   '休闲娱乐', '杭州', '拱墅区莫干山路66号', '0571-88880003', '12:00-02:00', 168, 4.6, 800,  150, '中式足疗按摩SPA'),
('云朵酒店',   '酒店民宿', '杭州', '滨江区江南大道500号', '0571-88880004', '24小时',    320, 4.7, 950,  260, '江景商务酒店'),
('美发沙龙',   '丽人',   '杭州', '萧山区市心路20号',  '0571-88880005', '09:00-21:00', 120, 4.4, 600,  90,  '日系造型设计');

INSERT INTO `seckill_voucher`
(`shop_id`, `title`, `sub_title`, `stock`, `begin_time`, `end_time`, `pay_value`, `actual_value`, `status`)
VALUES
    (1, '老王火锅 5 折券',  '限时秒杀，手慢无', 100, '2026-01-01 00:00:00', '2030-12-31 23:59:59', 4900, 5000, 1),
    (2, '星聚咖啡 8 折券',  '每日一杯',        50,  '2026-01-01 00:00:00', '2030-12-31 23:59:59', 2800, 700,  1);

-- ============================================================
-- 阶段 6：预约到店
-- ============================================================
DROP TABLE IF EXISTS `shop_booking`;
CREATE TABLE `shop_booking` (
                                `id`           BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
                                `shop_id`      BIGINT   NOT NULL COMMENT '商家id',
                                `user_id`      BIGINT   NOT NULL COMMENT '预约用户',
                                `booking_time` DATETIME NOT NULL COMMENT '预约到店时间',
                                `people`       INT      NOT NULL DEFAULT 1 COMMENT '人数',
                                `remark`       VARCHAR(255) DEFAULT NULL COMMENT '备注',
                                `status`       TINYINT  NOT NULL DEFAULT 1 COMMENT '1待确认 2已确认 3已取消 4已完成',
                                `create_time`  DATETIME DEFAULT CURRENT_TIMESTAMP,
                                `update_time`  DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                                PRIMARY KEY (`id`),
                                KEY `idx_shop_id` (`shop_id`),
                                KEY `idx_user_id` (`user_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '到店预约';