package com.kern.coremall.productservice.entity;


import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 *
 * Created by kern on 2026/11/16
 */
@Data
@TableName(value = "t_product_spu", autoResultMap = true)
public class ProductSpuEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String spuCode;

    private String spuName;

    private Long categoryId;

    private Long brandId;

    private String mainImage;

    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<String> subImages;

    private String detailHtml;

    private Integer status;

    @Version
    private Integer version;

    @TableLogic
    private Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    private String createBy;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}