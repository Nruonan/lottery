package com.example.lottery_demo.controller;

import com.example.lottery_demo.service.StockSyncService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 库存管理Controller
 * 提供库存同步相关的API接口
 */
@Slf4j
@RestController
@RequestMapping("/api/stock")
@RequiredArgsConstructor
public class StockController {

    private final StockSyncService stockSyncService;

    /**
     * 手动触发库存同步
     */
    @PostMapping("/sync")
    public Map<String, Object> syncStock() {
        Map<String, Object> result = new HashMap<>();
        try {
            stockSyncService.syncStockToMySQL();
            result.put("success", true);
            result.put("message", "库存同步任务已触发");
        } catch (Exception e) {
            log.error("手动触发库存同步失败", e);
            result.put("success", false);
            result.put("message", "库存同步失败: " + e.getMessage());
        }
        return result;
    }

    /**
     * 同步指定产品的库存
     */
    @PostMapping("/sync/{productId}")
    public Map<String, Object> syncProductStock(@PathVariable Long productId) {
        Map<String, Object> result = new HashMap<>();
        try {
            boolean success = stockSyncService.syncProductStock(productId);
            result.put("success", success);
            result.put("message", success ? "库存同步成功" : "库存同步失败");
        } catch (Exception e) {
            log.error("同步产品库存失败: productId={}", productId, e);
            result.put("success", false);
            result.put("message", "库存同步失败: " + e.getMessage());
        }
        return result;
    }

    /**
     * 从MySQL恢复库存到Redis
     */
    @PostMapping("/restore/{productId}")
    public Map<String, Object> restoreStock(@PathVariable Long productId) {
        Map<String, Object> result = new HashMap<>();
        try {
            boolean success = stockSyncService.restoreStockFromMySQL(productId);
            result.put("success", success);
            result.put("message", success ? "库存恢复成功" : "库存恢复失败");
        } catch (Exception e) {
            log.error("恢复产品库存失败: productId={}", productId, e);
            result.put("success", false);
            result.put("message", "库存恢复失败: " + e.getMessage());
        }
        return result;
    }

    /**
     * 批量恢复所有产品库存到Redis
     */
    @PostMapping("/restore/all")
    public Map<String, Object> restoreAllStock() {
        Map<String, Object> result = new HashMap<>();
        try {
            stockSyncService.restoreAllStockFromMySQL();
            result.put("success", true);
            result.put("message", "批量库存恢复任务已触发");
        } catch (Exception e) {
            log.error("批量恢复库存失败", e);
            result.put("success", false);
            result.put("message", "批量库存恢复失败: " + e.getMessage());
        }
        return result;
    }

    /**
     * 检查库存一致性
     */
    @GetMapping("/consistency/check")
    public Map<String, Object> checkConsistency() {
        Map<String, Object> result = new HashMap<>();
        try {
            List<StockSyncService.StockInconsistency> inconsistencies =
                stockSyncService.checkStockConsistency();

            result.put("success", true);
            result.put("inconsistencies", inconsistencies);
            result.put("count", inconsistencies.size());
            result.put("message", inconsistencies.isEmpty() ?
                "所有库存数据一致" : "发现 " + inconsistencies.size() + " 个不一致的产品");
        } catch (Exception e) {
            log.error("检查库存一致性失败", e);
            result.put("success", false);
            result.put("message", "检查库存一致性失败: " + e.getMessage());
        }
        return result;
    }
}