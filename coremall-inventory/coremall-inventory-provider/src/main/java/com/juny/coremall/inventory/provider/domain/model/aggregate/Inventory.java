package com.juny.coremall.inventory.provider.domain.model.aggregate;


import com.juny.coremall.inventory.provider.domain.exception.InventoryDomainException;
import com.juny.coremall.inventory.provider.domain.model.valueobject.SkuId;

/**
 * 库存聚合根。
 * 守护三个不变量。
 * 1. available_stock >= 0
 * 2. locked_stock >= 0
 * 3. 总是守恒：available + locked + sold 在 INIT / LOCK / RELEASE / CONFIRM 过程中不变
 * <p>
 * Created by jun.Y on 2026/12/17
 */
public class Inventory {

    private Long id;
    private SkuId skuId;
    private Long warehouseId;
    private int availableStock;
    private int lockedStock;
    private int soldStock;
    private int version;

    private Inventory() {
    }

    public static Inventory initialize(SkuId skuId, Long warehouseId, int initialStock) {
        if (initialStock < 0) {
            throw new InventoryDomainException("初始库存不能为负数");
        }
        Inventory inv = new Inventory();
        inv.skuId = skuId;
        inv.warehouseId = warehouseId;
        inv.availableStock = initialStock;
        inv.lockedStock = 0;
        inv.soldStock = 0;
        return inv;
    }

    public static Inventory reconstitute(Long id, SkuId skuId, Long warehouseId,
                                         int available, int locked, int sold, int version) {
        Inventory inv = new Inventory();
        inv.id = id;
        inv.skuId = skuId;
        inv.warehouseId = warehouseId;
        inv.availableStock = available;
        inv.lockedStock = locked;
        inv.soldStock = sold;
        inv.version = version;
        return inv;
    }

    /**
     * 锁定库存：available -> locked
     */
    public void lock(int quantity) {
        if (quantity < 0) {
            throw new InventoryDomainException("锁定数量必须大于0");
        }
        if (availableStock < quantity) {
            throw new InventoryDomainException(
                    "库存不足，当前可售=" + availableStock + ", 需要=" + quantity);

        }
        this.availableStock -= quantity;
        this.lockedStock += quantity;
    }

    /**
     * 释放锁定：locked -> available
     */
    public void release(int quantity) {
        if (quantity <= 0) {
            throw new InventoryDomainException("释放数量必须大于0");
        }
        if (lockedStock < quantity) {
            throw new InventoryDomainException(
                    "锁定库存不足，当前锁定=" + lockedStock + ", 需要释放=" + quantity);
        }
        this.lockedStock -= quantity;
        this.availableStock += quantity;
    }

    /**
     * 确认扣减：locked -> sold
     */
    public void confirm(int quantity) {
        if (quantity < 0) {
            throw new InventoryDomainException("确认数量必须大于0");
        }
        if (lockedStock < quantity) {
            throw new InventoryDomainException(
                    "锁定库存不足，当前锁定=" + lockedStock + "，需要确认=" + quantity);
        }
        this.lockedStock -= quantity;
        this.soldStock += quantity;
    }

    public void assignId(Long id) {
        this.id = id;
    }

    public Long getId() {
        return id;
    }

    public SkuId getSkuId() {
        return skuId;
    }

    public Long getWarehouseId() {
        return warehouseId;
    }

    public int getAvailableStock() {
        return availableStock;
    }

    public int getLockedStock() {
        return lockedStock;
    }

    public int getSoldStock() {
        return soldStock;
    }

    public int getVersion() {
        return version;
    }
}
