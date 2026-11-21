CREATE
DATABASE IF NOT EXISTS `coremall_product_db`
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

USE
`coremall_product_db`;

DROP TABLE IF EXISTS `t_product_spu`;
CREATE TABLE `t_product_spu`
(
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `spu_code`    VARCHAR(32)  NOT NULL COMMENT 'SPU编码，全局唯一',
    `spu_name`    VARCHAR(128) NOT NULL COMMENT '商品名称',
    `category_id` BIGINT       NOT NULL COMMENT '类目ID',
    `brand_id`    BIGINT                DEFAULT NULL COMMENT '品牌ID',
    `main_image`  VARCHAR(512)          DEFAULT NULL COMMENT '主图URL',
    `sub_images`  JSON                  DEFAULT NULL COMMENT '轮播图URL数组',
    `detail_html` MEDIUMTEXT COMMENT '商品详情富文本',
    `status`      TINYINT      NOT NULL DEFAULT 0 COMMENT '商品状态：0-草稿 1-上架 2-下架',
    `version`     INT          NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    `deleted`     TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除',
    `create_by`   VARCHAR(64)           DEFAULT NULL COMMENT '创建人',
    `update_by`   VARCHAR(64)           DEFAULT NULL COMMENT '更新人',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_spu_code` (`spu_code`),
    KEY           `idx_category_id` (`category_id`),
    KEY           `idx_brand_id` (`brand_id`),
    KEY           `idx_status_create_time` (`status`, `create_time`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '商品SPU主表';

DROP TABLE IF EXISTS `t_product_sku`;
CREATE TABLE `t_product_sku`
(
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `spu_id`      BIGINT UNSIGNED NOT NULL                COMMENT '所属SPU ID',
    `sku_code`    VARCHAR(32)    NOT NULL COMMENT 'SKU编码，全局唯一',
    `sku_name`    VARCHAR(128)   NOT NULL COMMENT 'SKU名称',
    `spec_json`   JSON                    DEFAULT NULL COMMENT '规格JSON，如 {"颜色":"黑","内存":"256G"}',
    `price`       DECIMAL(10, 2) NOT NULL COMMENT '销售价，单位元',
    `stock`       INT            NOT NULL DEFAULT 0 COMMENT '可用库存',
    `status`      TINYINT        NOT NULL DEFAULT 0 COMMENT 'SKU状态：0-草稿 1-上架 2-下架',
    `version`     INT            NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    `deleted`     TINYINT        NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除',
    `create_by`   VARCHAR(64)             DEFAULT NULL COMMENT '创建人',
    `update_by`   VARCHAR(64)             DEFAULT NULL COMMENT '更新人',
    `create_time` DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sku_code` (`sku_code`),
    KEY           `idx_spu_id` (`spu_id`),
    KEY           `idx_spu_id_status` (`spu_id`, `status`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '商品SKU表';