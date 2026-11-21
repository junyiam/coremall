package com.kern.coremall.productservice.convert;


/**
 * 商品域对象转换器。
 * 转换方向约定：Request -> Cmd -> Entity -> VO。
 * 仅映射业务所需字段，实体的技术字段（version/deleted 等）不参与转换。
 * Created by kern on 2026/11/16
 */

import com.kern.coremall.productservice.adapter.web.dto.request.ProductCreateRequest;
import com.kern.coremall.productservice.dto.cmd.ProductCreateCmd;
import com.kern.coremall.productservice.dto.cmd.ProductSkuCmd;
import com.kern.coremall.productservice.entity.ProductSkuEntity;
import com.kern.coremall.productservice.entity.ProductSpuEntity;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

@Mapper(
        componentModel = MappingConstants.ComponentModel.SPRING,
        unmappedSourcePolicy = ReportingPolicy.IGNORE
)
public interface ProductConverter {

    ProductCreateCmd toCreateCmd(ProductCreateRequest request);

    ProductSpuEntity toSpuEntity(ProductCreateCmd cmd);

    ProductSkuEntity toSkuEntity(ProductSkuCmd cmd);
}
