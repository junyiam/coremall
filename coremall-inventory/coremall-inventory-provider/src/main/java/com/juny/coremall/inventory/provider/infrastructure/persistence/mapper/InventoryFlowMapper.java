package com.juny.coremall.inventory.provider.infrastructure.persistence.mapper;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.juny.coremall.inventory.provider.infrastructure.persistence.po.InventoryFlowPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 *
 * Created by jun.Y on 2026/12/18
 */
@Mapper
public interface InventoryFlowMapper extends BaseMapper<InventoryFlowPO> {

    /**
     * 检查同一订单对同一 SKU 的某类操作是否已执行过（幂等判断）
     */
    @Select("""
            SELECT COUNT(1) FROM t_inventory_flow
            WHERE order_id = #{orderId} AND sku_id = #{skuId}
              AND operation_type = #{operationType}
            """)
    long countByOrderAndOperation(@Param("orderId") Long orderId,
                                  @Param("skuId") Long skuId,
                                  @Param("operationType") String operationType);
}
