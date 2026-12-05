package com.cat.wom.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(schema = "integration", name = "order_items")
public class OrderItemEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "order_item_id")
    private Long orderItemId;

    @Column(name = "order_id")
    private Long orderId;

    @Column(name = "item_type")
    private String itemType;

    @Column(name = "legacy_item_id")
    private Long legacyItemId;

    private int sequence;

    private String status;

    @Column(name = "external_reference")
    private String externalReference;

    protected OrderItemEntity() {
    }

    public static OrderItemEntity of(long orderId, String itemType, Long legacyItemId, int sequence, String status) {
        OrderItemEntity entity = new OrderItemEntity();
        entity.orderId = orderId;
        entity.itemType = itemType;
        entity.legacyItemId = legacyItemId;
        entity.sequence = sequence;
        entity.status = status;
        return entity;
    }

    public Long getOrderItemId() {
        return orderItemId;
    }

    public Long getOrderId() {
        return orderId;
    }

    public String getItemType() {
        return itemType;
    }

    public Long getLegacyItemId() {
        return legacyItemId;
    }

    public int getSequence() {
        return sequence;
    }

    public String getStatus() {
        return status;
    }

    public String getExternalReference() {
        return externalReference;
    }
}
