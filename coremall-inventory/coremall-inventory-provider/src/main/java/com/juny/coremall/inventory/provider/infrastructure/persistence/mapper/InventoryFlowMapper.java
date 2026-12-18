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
     * 在持有库存行锁后做当前读，确认同一订单、库存记录和操作类型是否已执行。
     * FOR UPDATE 避免可重复读快照看不到并发事务刚提交的流水。
     */
    @Select("""
            SELECT id FROM t_inventory_flow
            WHERE order_id = #{orderId} AND inventory_id = #{inventoryId}
              AND operation_type = #{operationType}
            LIMIT 1 FOR UPDATE
            """)
    Long selectOrderOperationIdForUpdate(@Param("orderId") Long orderId,
                                         @Param("inventoryId") Long inventoryId,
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
