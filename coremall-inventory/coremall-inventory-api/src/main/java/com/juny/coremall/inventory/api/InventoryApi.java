package com.juny.coremall.inventory.api;


import com.juny.coremall.inventory.api.dto.request.*;
import com.juny.coremall.inventory.api.dto.response.InventoryFlowPageResponse;
import com.juny.coremall.inventory.api.dto.response.InventorySnapshotResponse;
import com.juny.coremall.inventory.api.dto.response.StockOperationResponse;

/**
 *
 * Created by jun.Y on 2026/12/17
 */
public interface InventoryApi {

    /**
     * 初始化库存：商品创建 SKU 后调用。
     * 同一（skuId, warehouseId）已存在时幂等返回，不重置库存。
     */
    void initializeStock(InitializeStockRequest request);

    /**
     * 锁定库存：下单时调用。
     */
    StockOperationResponse lockStock(LockStockRequest request);

    /**
     * 释放库存：订单取消时调用。
     */
    StockOperationResponse releaseStock(ReleaseStockRequest request);

    /**
     * 确认扣减：支付成功后调用。
     * 将 locked_stock 转为 sold_stock，不再归还 available。
     */
    StockOperationResponse confirmStock(ConfirmStockRequest request);

    /**
     * 查询库存快照：商品详情页展示使用。
     */
    InventorySnapshotResponse getSnapshot(GetSnapshotRequest request);

    /**
     * 查询库存流水：后台审计使用。
     */
    InventoryFlowPageResponse getFlowPage(GetFlowPageRequest request);
}
