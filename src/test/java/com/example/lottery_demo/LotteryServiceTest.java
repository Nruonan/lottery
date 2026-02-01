package com.example.lottery_demo;

import com.example.lottery_demo.dto.LotteryRequest;
import com.example.lottery_demo.dto.LotteryResponse;
import com.example.lottery_demo.service.LotteryService;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 抽奖服务测试类
 */
@Slf4j
@SpringBootTest
@ActiveProfiles("test")
class LotteryServiceTest {

    @Autowired
    private LotteryService lotteryService;

    /**
     * 测试单次抽奖
     */
    @Test
    void testSingleDraw() {
        LotteryRequest request = new LotteryRequest();
        request.setUserId(1L);
        request.setActivityId(1L);
        request.setRequestId(UUID.randomUUID().toString());
        request.setClientIp("127.0.0.1");
        request.setUserAgent("Test-Agent");

        LotteryResponse response = lotteryService.drawLottery(request);

        log.info("抽奖结果: code={}, message={}, isWinner={}, recordId={}",
                response.getCode(), response.getMessage(), response.getIsWinner(), response.getRecordId());

        if (response.getIsWinner() && response.getPrizeInfo() != null) {
            log.info("中奖产品: productId={}, productName={}",
                    response.getPrizeInfo().getProductId(), response.getPrizeInfo().getProductName());
        }
    }

    /**
     * 测试并发抽奖
     */
    @Test
    void testConcurrentDraw() throws InterruptedException {
        int threadCount = 50;
        int drawCountPerThread = 10;
        CountDownLatch latch = new CountDownLatch(threadCount);
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger winCount = new AtomicInteger(0);
        AtomicInteger errorCount = new AtomicInteger(0);

        for (int i = 0; i < threadCount; i++) {
            final int threadIndex = i;
            executor.submit(() -> {
                try {
                    for (int j = 0; j < drawCountPerThread; j++) {
                        LotteryRequest request = new LotteryRequest();
                        request.setUserId((long) (threadIndex % 3 + 1)); // 使用3个测试用户
                        request.setActivityId(1L);
                        request.setRequestId(UUID.randomUUID().toString());
                        request.setClientIp("127.0.0.1");
                        request.setUserAgent("Test-Agent-" + threadIndex);

                        try {
                            LotteryResponse response = lotteryService.drawLottery(request);
                            if (response.getCode() == 200) {
                                successCount.incrementAndGet();
                                if (response.getIsWinner()) {
                                    winCount.incrementAndGet();
                                    log.info("线程{}-{}中奖: productName={}",
                                            threadIndex, j,
                                            response.getPrizeInfo() != null ? response.getPrizeInfo().getProductName() : "未知");
                                }
                            } else {
                                log.warn("线程{}-{}抽奖失败: code={}, message={}",
                                        threadIndex, j, response.getCode(), response.getMessage());
                            }
                        } catch (Exception e) {
                            errorCount.incrementAndGet();
                            log.error("线程{}-{}抽奖异常", threadIndex, j, e);
                        }

                        // 避免请求过于频繁
                        Thread.sleep(100);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        executor.shutdown();

        log.info("并发抽奖测试完成: 总请求数={}, 成功数={}, 中奖数={}, 错误数={}, 中奖率={}%",
                threadCount * drawCountPerThread, successCount.get(), winCount.get(), errorCount.get(),
                successCount.get() > 0 ? (double) winCount.get() / successCount.get() * 100 : 0);
    }

    /**
     * 测试幂等性
     */
    @Test
    void testIdempotency() {
        String requestId = UUID.randomUUID().toString();

        // 第一次请求
        LotteryRequest request1 = new LotteryRequest();
        request1.setUserId(1L);
        request1.setActivityId(1L);
        request1.setRequestId(requestId);
        request1.setClientIp("127.0.0.1");
        request1.setUserAgent("Test-Agent");

        LotteryResponse response1 = lotteryService.drawLottery(request1);

        // 第二次请求（相同requestId）
        LotteryRequest request2 = new LotteryRequest();
        request2.setUserId(1L);
        request2.setActivityId(1L);
        request2.setRequestId(requestId);
        request2.setClientIp("127.0.0.1");
        request2.setUserAgent("Test-Agent");

        LotteryResponse response2 = lotteryService.drawLottery(request2);

        log.info("幂等性测试结果:");
        log.info("第一次: code={}, isWinner={}, recordId={}",
                response1.getCode(), response1.getIsWinner(), response1.getRecordId());
        log.info("第二次: code={}, isWinner={}, recordId={}",
                response2.getCode(), response2.getIsWinner(), response2.getRecordId());

        // 验证两次结果应该相同
        assert response1.getCode().equals(response2.getCode());
        assert response1.getIsWinner().equals(response2.getIsWinner());
        assert response1.getRecordId().equals(response2.getRecordId());

        log.info("幂等性测试通过");
    }
}