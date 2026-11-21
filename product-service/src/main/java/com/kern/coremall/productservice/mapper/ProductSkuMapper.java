package com.kern.coremall.productservice.mapper;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.kern.coremall.productservice.entity.ProductSkuEntity;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 *
 * Created by kern on 2026/11/16
 */

public interface ProductSkuMapper extends BaseMapper<ProductSkuEntity> {
    int insertBatch(@Param("skus")List<ProductSkuEntity> skus);
}
