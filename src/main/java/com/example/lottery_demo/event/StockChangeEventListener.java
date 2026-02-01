package com.example.lottery_demo.event;

import com.example.lottery_demo.entity.Product;
import com.example.lottery_demo.mapper.ProductMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 库存变更事件监听器
 * 负责处理库存变更事件，同步到MySQL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StockChangeEventListener {

    private final ProductMapper productMapper;

    /**
     * 处理库存变更事件
     * @param event 库存变更事件
     */
    @Async
    @EventListener
    @Transactional
    public void handleStockChangeEvent(StockChangeEvent event) {
        try {
            log.info("处理库存变更事件: productId={}, changeType={}, oldStock={}, newStock={}",
                    event.getProductId(), event.getChangeType(), event.getOldStock(), event.getNewStock());

            // 更新MySQL中的库存
            Product product = new Product();
            product.setId(event.getProductId());
            product.setRemainingStock(event.getNewStock());

            int updateCount = productMapper.updateById(product);

            if (updateCount > 0) {
                log.info("MySQL库存同步成功: productId={}, newStock={}, businessId={}",
                        event.getProductId(), event.getNewStock(), event.getBusinessId());
            } else {
                log.warn("MySQL库存同步失败，产品可能不存在: productId={}", event.getProductId());
            }

        } catch (Exception e) {
            log.error("处理库存变更事件失败: productId={}, businessId={}",
                    event.getProductId(), event.getBusinessId(), e);

            // 可以在这里创建补偿任务
            // createStockSyncCompensationTask(event);
        }
    }
}