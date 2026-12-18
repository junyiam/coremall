package com.juny.coremall.inventory.provider.infrastructure.persistence.mapper;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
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


    /**
     * 分页查询流水：显示列， 不 SELECT *。
     * 走 idx_sku_time(sku_id, created_at DESC) 索引。
     */
    @Select("""
            SELECT id, inventory_id, sku_id, operation_type, quantity,
                   order_id, trace_id, created_at
            FROM t_inventory_flow
            WHERE sku_id = #{skuId}
            ORDER BY created_at DESC
            """)
    IPage<InventoryFlowPO> selectFlowPage(IPage<InventoryFlowPO> page,
                                          @Param("skuId") Long skuId);
}
