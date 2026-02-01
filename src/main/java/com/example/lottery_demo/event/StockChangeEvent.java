package com.example.lottery_demo.event;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/**
 * 库存变更事件
 */
@Getter
public class StockChangeEvent extends ApplicationEvent {

    private final Long productId;
    private final Integer oldStock;
    private final Integer newStock;
    private final String businessId;
    private final String changeType; // DEDUCT, ROLLBACK, INIT

    public StockChangeEvent(Object source, Long productId, Integer oldStock,
                           Integer newStock, String businessId, String changeType) {
        super(source);
        this.productId = productId;
        this.oldStock = oldStock;
        this.newStock = newStock;
        this.businessId = businessId;
        this.changeType = changeType;
    }
}