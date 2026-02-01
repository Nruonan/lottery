package com.example.lottery_demo.service;

import com.example.lottery_demo.entity.Product;
import com.example.lottery_demo.entity.StockChangeLog;
import com.example.lottery_demo.mapper.ProductMapper;
import com.example.lottery_demo.mapper.StockChangeLogMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 库存同步服务
 * 负责Redis和MySQL之间的库存数据同步
 */
@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "lottery.stock.sync.enabled", havingValue = "true", matchIfMissing = true)
public class StockSyncService {

    private final RedisService redisService;
    private final ProductMapper productMapper;
    private final StockChangeLogMapper stockChangeLogMapper;

    /**
     * 定时同步库存到MySQL
     * 每5分钟执行一次
     */
    @Scheduled(fixedRateString = "${lottery.stock.sync.interval:300000}")
    @Transactional
    public void syncStockToMySQL() {
        try {
            log.info("开始定时同步库存到MySQL");

            // 获取所有有效产品
            List<Product> products = productMapper.selectList(null);
            int syncCount = 0;
            int errorCount = 0;

            for (Product product : products) {
                try {
                    // 获取Redis中的库存
                    Integer redisStock = redisService.getStock(product.getId());

                    // 如果Redis库存与MySQL库存不一致，则同步
                    if (!redisStock.equals(product.getRemainingStock())) {
                        log.info("发现库存不一致: productId={}, mysql={}, redis={}",
                                product.getId(), product.getRemainingStock(), redisStock);

                        // 只更新库存字段，避免覆盖其他字段
                        Integer oldStock = product.getRemainingStock();
                        productMapper.updateStockOnly(product.getId(), redisStock);

                        // 记录同步日志
                        recordStockSyncLog(product.getId(), oldStock, redisStock, "SCHEDULED_SYNC");

                        syncCount++;
                        log.info("库存同步成功: productId={}, oldStock={}, newStock={}",
                                product.getId(), oldStock, redisStock);
                    }
                } catch (Exception e) {
                    errorCount++;
                    log.error("库存同步失败: productId={}", product.getId(), e);
                }
            }

            log.info("定时库存同步完成: 总数={}, 同步={}, 错误={}",
                    products.size(), syncCount, errorCount);

        } catch (Exception e) {
            log.error("定时库存同步异常", e);
        }
    }

    /**
     * 手动同步指定产品的库存
     * @param productId 产品ID
     * @return 是否同步成功
     */
    @Transactional
    public boolean syncProductStock(Long productId) {
        try {
            Product product = productMapper.selectById(productId);
            if (product == null) {
                log.warn("产品不存在: productId={}", productId);
                return false;
            }

            Integer redisStock = redisService.getStock(productId);

            if (!redisStock.equals(product.getRemainingStock())) {
                Integer oldStock = product.getRemainingStock();

                // 只更新库存字段，避免覆盖其他字段
                productMapper.updateStockOnly(productId, redisStock);

                // 记录同步日志
                recordStockSyncLog(productId, oldStock, redisStock, "MANUAL_SYNC");

                log.info("手动库存同步成功: productId={}, oldStock={}, newStock={}",
                        productId, oldStock, redisStock);
                return true;
            } else {
                log.info("库存已一致，无需同步: productId={}, stock={}", productId, redisStock);
                return true;
            }

        } catch (Exception e) {
            log.error("手动库存同步失败: productId={}", productId, e);
            return false;
        }
    }

    /**
     * 从MySQL恢复库存到Redis
     * @param productId 产品ID
     * @return 是否恢复成功
     */
    public boolean restoreStockFromMySQL(Long productId) {
        try {
            Product product = productMapper.selectById(productId);
            if (product == null) {
                log.warn("产品不存在: productId={}", productId);
                return false;
            }

            // 将MySQL库存写入Redis
            redisService.initStock(productId, product.getRemainingStock());

            log.info("库存恢复成功: productId={}, stock={}", productId, product.getRemainingStock());
            return true;

        } catch (Exception e) {
            log.error("库存恢复失败: productId={}", productId, e);
            return false;
        }
    }

    /**
     * 批量恢复所有产品库存到Redis
     */
    @Transactional
    public void restoreAllStockFromMySQL() {
        try {
            log.info("开始批量恢复库存到Redis");

            List<Product> products = productMapper.selectList(null);
            int successCount = 0;
            int errorCount = 0;

            for (Product product : products) {
                try {
                    redisService.initStock(product.getId(), product.getRemainingStock());
                    successCount++;
                } catch (Exception e) {
                    errorCount++;
                    log.error("恢复库存失败: productId={}", product.getId(), e);
                }
            }

            log.info("批量库存恢复完成: 总数={}, 成功={}, 失败={}",
                    products.size(), successCount, errorCount);

        } catch (Exception e) {
            log.error("批量库存恢复异常", e);
        }
    }

    /**
     * 检查库存一致性
     * @return 不一致的产品列表
     */
    public List<StockInconsistency> checkStockConsistency() {
        List<StockInconsistency> inconsistencies = new ArrayList<>();

        try {
            List<Product> products = productMapper.selectList(null);

            for (Product product : products) {
                try {
                    Integer redisStock = redisService.getStock(product.getId());

                    if (!redisStock.equals(product.getRemainingStock())) {
                        StockInconsistency inconsistency = new StockInconsistency();
                        inconsistency.setProductId(product.getId());
                        inconsistency.setProductName(product.getProductName());
                        inconsistency.setMysqlStock(product.getRemainingStock());
                        inconsistency.setRedisStock(redisStock);
                        inconsistency.setDifference(redisStock - product.getRemainingStock());

                        inconsistencies.add(inconsistency);
                    }
                } catch (Exception e) {
                    log.error("检查库存一致性失败: productId={}", product.getId(), e);
                }
            }

        } catch (Exception e) {
            log.error("检查库存一致性异常", e);
        }

        return inconsistencies;
    }

    /**
     * 记录库存同步日志
     * @param productId 产品ID
     * @param oldStock 旧库存
     * @param newStock 新库存
     * @param syncType 同步类型
     */
    private void recordStockSyncLog(Long productId, Integer oldStock, Integer newStock, String syncType) {
        try {
            StockChangeLog stockLog = new StockChangeLog();
            stockLog.setProductId(productId);
            stockLog.setChangeType(4); // 4-同步
            stockLog.setChangeAmount(newStock - oldStock);
            stockLog.setBeforeStock(oldStock);
            stockLog.setAfterStock(newStock);
            stockLog.setBusinessId(syncType + "_" + System.currentTimeMillis());
            stockLog.setOperator("system");
            stockLog.setRemark("库存同步: " + syncType);

            stockChangeLogMapper.insert(stockLog);

        } catch (Exception e) {
            log.error("记录库存同步日志失败: productId={}", productId, e);
        }
    }

    /**
     * 库存不一致信息
     */
    public static class StockInconsistency {
        private Long productId;
        private String productName;
        private Integer mysqlStock;
        private Integer redisStock;
        private Integer difference;

        // Getters and Setters
        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }

        public String getProductName() { return productName; }
        public void setProductName(String productName) { this.productName = productName; }

        public Integer getMysqlStock() { return mysqlStock; }
        public void setMysqlStock(Integer mysqlStock) { this.mysqlStock = mysqlStock; }

        public Integer getRedisStock() { return redisStock; }
        public void setRedisStock(Integer redisStock) { this.redisStock = redisStock; }

        public Integer getDifference() { return difference; }
        public void setDifference(Integer difference) { this.difference = difference; }
    }
}