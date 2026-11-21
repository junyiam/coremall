package com.kern.coremall.productservice.service.impl;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.kern.coremall.common.core.exception.BizException;
import com.kern.coremall.common.core.exception.ErrorCode;
import com.kern.coremall.productservice.convert.ProductConverter;
import com.kern.coremall.productservice.dto.cmd.ProductCreateCmd;
import com.kern.coremall.productservice.dto.cmd.ProductSkuCmd;
import com.kern.coremall.productservice.entity.ProductSkuEntity;
import com.kern.coremall.productservice.entity.ProductSpuEntity;
import com.kern.coremall.productservice.enums.ProductStatus;
import com.kern.coremall.productservice.mapper.ProductSkuMapper;
import com.kern.coremall.productservice.mapper.ProductSpuMapper;
import com.kern.coremall.productservice.service.ProductService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 *
 * Created by kern on 2026/11/16
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductSpuMapper spuMapper;
    private final ProductSkuMapper skuMapper;
    private final ProductConverter converter;

    /**
     * 当前操作人。生产环境应从 SecurityContext / Header / RPC 上下文中获取。
     *
     * @return
     */
    private static String currentUser() {
        return "system";
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createProduct(ProductCreateCmd cmd) {
        if (cmd.getSkuList() == null || cmd.getSkuList().isEmpty()) {
            throw new BizException(ErrorCode.PRODUCT_SKU_EMPTY);
        }

        // 提前校验，降低依赖唯一索引冲突的概率; 并发场景仍由 uk_spu_code 兜底
        Long exists = spuMapper.selectCount(new LambdaQueryWrapper<ProductSpuEntity>()
                .eq(ProductSpuEntity::getSpuCode, cmd.getSpuCode()));
        if (exists != null && exists > 0) {
            throw new BizException(ErrorCode.PRODUCT_SPU_CODE_DUPLICATE);
        }

        ProductSpuEntity spu = converter.toSpuEntity(cmd);
        spu.setStatus(ProductStatus.DRAFT.getCode());
        spuMapper.insert(spu);

        LocalDateTime now = LocalDateTime.now();
        String operator = currentUser();
        List<ProductSkuEntity> skus = cmd.getSkuList().stream()
                .map(skuCmd -> buildSkuEntity(skuCmd, spu.getId(), now, operator))
                .toList();
        skuMapper.insertBatch(skus);

        log.info("商品创建成功， spuId={}, spuCode={}, skuCount={}", spu.getId(), spu.getSpuCode(), skus.size());
        return spu.getId();
    }

    private ProductSkuEntity buildSkuEntity(ProductSkuCmd skuCmd,
                                            Long spuId,
                                            LocalDateTime now,
                                            String operator) {
        ProductSkuEntity sku = converter.toSkuEntity(skuCmd);
        sku.setSpuId(spuId);
        sku.setCreateBy(operator);
        sku.setUpdateBy(operator);
        sku.setCreateTime(now);
        sku.setUpdateTime(now);
        return sku;
    }
}
