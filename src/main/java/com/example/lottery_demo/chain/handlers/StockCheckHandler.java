package com.example.lottery_demo.chain.handlers;

import com.example.lottery_demo.chain.LotteryCheckContext;
import com.example.lottery_demo.chain.LotteryCheckHandler;
import com.example.lottery_demo.dto.LotteryResponse;
import com.example.lottery_demo.entity.Product;
import com.example.lottery_demo.mapper.ProductMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 库存检查处理器
 * 检查活动是否有可用的奖品库存
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StockCheckHandler extends LotteryCheckHandler {

    private final ProductMapper productMapper;

    @Override
    protected LotteryResponse doCheck(LotteryCheckContext context) {
        log.debug("执行库存检查: activityId={}", context.getActivityId());

        // 获取可用奖品列表
        List<Product> availableProducts = productMapper.findAvailableProductsByActivityId(
                context.getActivityId());

        if (availableProducts.isEmpty()) {
            log.warn("暂无可用奖品: activityId={}", context.getActivityId());
            return LotteryResponse.failure(404, "暂无可用奖品");
        }

        // 将可用奖品列表保存到上下文中
        context.setAvailableProducts(availableProducts);

        log.debug("库存检查通过: activityId={}, availableProductCount={}",
                context.getActivityId(), availableProducts.size());
        return null;
    }

    @Override
    protected String getHandlerName() {
        return "库存检查处理器";
    }
}