package com.juny.coremall.inventory.provider.infrastructure.persistence.mapper;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.juny.coremall.inventory.provider.infrastructure.persistence.po.InventoryPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 *
 * Created by jun.Y on 2026/12/18
 */
@Mapper
public interface InventoryMapper extends BaseMapper<InventoryPO> {

    /**
     * 查询库存并加行锁（SELECT ... FOR UPDATE）。
     * 用于 LOCK / RELEASE / CONFIRM 场景，防止并发扣减导致超卖。
     * 必须在事务中调用。
     */
    @Select("""
            SELECT id, sku_id, warehouse_id, available_stock, locked_stock,
                   sold_stock, version
            FROM t_inventory
            WHERE sku_id = #{skuId} AND warehouse_id = #{warehouseId}
            FOR UPDATE
            """)
    InventoryPO selectForUpdate(@Param("skuId") Long skuId,
                                @Param("warehouseId") Long warehouseId);

    /**
     * 无锁查询，用于快照查询
     */
    @Select("""
            SELECT id, sku_id, warehouse_id, available_stock, locked_stock,
                   sold_stock, version
            FROM t_inventory
            WHERE sku_id = #{skuId} AND warehouse_id = #{warehouseId}
            """)
    InventoryPO selectBySkuId(@Param("skuId") Long skuId,
                              @Param("warehouseId") Long warehouseId);
}
