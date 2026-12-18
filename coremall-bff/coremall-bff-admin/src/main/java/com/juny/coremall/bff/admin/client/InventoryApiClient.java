package com.juny.coremall.bff.admin.client;


import com.juny.coremall.comm.auth.AuthConstants;
import com.juny.coremall.comm.exception.SystemException;
import com.juny.coremall.inventory.api.InventoryApi;
import com.juny.coremall.inventory.api.dto.request.GetSnapshotRequest;
import com.juny.coremall.inventory.api.dto.request.InitializeStockRequest;
import com.juny.coremall.inventory.api.dto.response.InventorySnapshotResponse;
import com.juny.coremall.product.api.enums.ProductErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.annotation.DubboReference;
import org.apache.dubbo.rpc.RpcContext;
import org.apache.dubbo.rpc.RpcException;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

/**
 * 库存中心 Dubbo 客户端。
 * <p>
 * 商品服务调用库存中心只做两件事：
 * <ul>
 *     <li>初始化库存：商品创建 SKU 后调用</li>
 *     <li>查询快照: 商品详情而展示可用库存</li>
 * </ul>
 * 锁定、释放、确认由订单服务调用，商品服务不涉及。
 * <p>
 * Created by jun.Y on 2026/12/18
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class InventoryApiClient {

    @DubboReference(version = "1.0.0", timeout = 2000, retries = 0,
            cluster = "failfast", check = false)
    private InventoryApi inventoryApi;

    /**
     * 初始化 SKU 库存。
     * 同一 skuId + warehouseId 已存在时幂等返回，不重置库存。
     *
     * @param skuId           SKU ID
     * @param initializeStock 初始可售库存
     * @param warehouseId     仓库ID, 0 表示默认仓
     */
    public void initializeStock(Long skuId, int initializeStock, Long warehouseId) {
        try {
            inventoryApi.initializeStock(new InitializeStockRequest(
                    skuId, initializeStock, warehouseId));
        } catch (RpcException e) {
            log.error("inventory initializeStock failed, skuId={}, warehouseId={}, traceId={}",
                    skuId, warehouseId, MDC.get(AuthConstants.MDC_TRACE_ID), e);
            if (e.isTimeout()) {
                throw new SystemException(ProductErrorCode.INVENTORY_SERVICE_TIMEOUT, e);
            }
            throw new SystemException(ProductErrorCode.INVENTORY_SERVICE_UNAVAILABLE, e);
        } finally {
            RpcContext.removeClientAttachment();
            RpcContext.removeServerContext();
        }
    }

    public InventorySnapshotResponse getSnapshot(Long skuId, Long warehouseId) {
        try {
            return inventoryApi.getSnapshot(
                    new GetSnapshotRequest(skuId, warehouseId));
        } catch (RpcException e) {
            log.warn("inventory getSnapshot failed, skuId={}, traceId={}",
                    skuId, MDC.get(AuthConstants.MDC_TRACE_ID), e);
            // 快照查询失败降级返回 0, 不影响商品详情展示
            return new InventorySnapshotResponse(skuId, warehouseId == null ? 0L : warehouseId, 0, 0, 0);

        } finally {
            RpcContext.removeClientAttachment();
            RpcContext.removeServerContext();
        }
    }
}
