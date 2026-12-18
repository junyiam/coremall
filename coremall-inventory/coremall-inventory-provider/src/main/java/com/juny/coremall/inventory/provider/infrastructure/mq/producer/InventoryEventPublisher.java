package com.juny.coremall.inventory.provider.infrastructure.mq.producer;


import com.juny.coremall.comm.auth.AuthConstants;
import com.juny.coremall.inventory.provider.infrastructure.mq.message.InventoryChangedMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.slf4j.MDC;
import org.springframework.messaging.MessagingException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;

/**
 *
 * Created by jun.Y on 2026/12/18
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class InventoryEventPublisher {

    private final RocketMQTemplate rocketMQTemplate;

    public void publishInventoryChanged(Long skuId, int availableStock) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            doSend(skuId, availableStock);
                        }
                    }
            );
        }
    }

    private void doSend(Long skuId, int availableStock) {
        try {
            InventoryChangedMessage message = new InventoryChangedMessage(
                    skuId, availableStock, LocalDateTime.now(), MDC.get(AuthConstants.MDC_TRACE_ID));
            rocketMQTemplate.convertAndSend("inventory-changed-topic", message);
            log.info("inventory changed event sent, skuId={}, available={}",
                    skuId, availableStock);
        } catch (MessagingException e) {
            // 事件发送失败不回滚已提交的库存事务，消费方下次变更时会收到正确值
           log.error("inventory changed event failed, skuId={}", skuId, e);
        }
    }
}
