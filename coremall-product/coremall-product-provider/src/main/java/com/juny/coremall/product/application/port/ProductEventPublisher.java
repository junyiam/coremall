package com.juny.coremall.product.application.port;


/**
 *
 * Created by jun.Y on 2026/12/10
 */
public interface ProductEventPublisher {
    void publishProductCreated(Long productId);

    void publishProductUpdated(Long productId);

    void publishProductDeleted(Long productId);

    void publishProductPublished(Long productId);
}
