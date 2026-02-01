package com.example.lottery_demo.controller;

import com.example.lottery_demo.dto.LotteryRequest;
import com.example.lottery_demo.dto.LotteryResponse;
import com.example.lottery_demo.entity.LotteryActivity;
import com.example.lottery_demo.entity.Product;
import com.example.lottery_demo.entity.UserLotteryRecord;
import com.example.lottery_demo.mapper.LotteryActivityMapper;
import com.example.lottery_demo.mapper.ProductMapper;
import com.example.lottery_demo.service.CompensationTaskService;
import com.example.lottery_demo.service.LotteryService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * 抽奖控制器
 * 提供抽奖相关的REST API
 */
@Slf4j
@RestController
@RequestMapping("/api/lottery")
@RequiredArgsConstructor
public class LotteryController {

    private final LotteryService lotteryService;
    private final LotteryActivityMapper activityMapper;
    private final ProductMapper productMapper;
    private final CompensationTaskService compensationTaskService;

    /**
     * 执行抽奖
     * @param request 抽奖请求
     * @param httpRequest HTTP请求
     * @return 抽奖结果
     */
    @PostMapping("/draw")
    public ResponseEntity<LotteryResponse> drawLottery(@Valid @RequestBody LotteryRequest request,
                                                      HttpServletRequest httpRequest) {
        try {
            // 设置客户端信息
            if (request.getRequestId() == null || request.getRequestId().trim().isEmpty()) {
                request.setRequestId(UUID.randomUUID().toString());
            }
            request.setClientIp(getClientIp(httpRequest));
            request.setUserAgent(httpRequest.getHeader("User-Agent"));

            log.info("收到抽奖请求: userId={}, activityId={}, requestId={}, clientIp={}",
                    request.getUserId(), request.getActivityId(), request.getRequestId(), request.getClientIp());

            LotteryResponse response = lotteryService.drawLottery(request);

            log.info("抽奖请求处理完成: userId={}, activityId={}, isWinner={}, code={}",
                    request.getUserId(), request.getActivityId(), response.getIsWinner(), response.getCode());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("抽奖请求处理异常: userId={}, activityId={}",
                    request.getUserId(), request.getActivityId(), e);

            LotteryResponse errorResponse = LotteryResponse.failure(500, "系统异常，请稍后重试");
            return ResponseEntity.status(500).body(errorResponse);
        }
    }

    /**
     * 获取正在进行的活动列表
     * @return 活动列表
     */
    @GetMapping("/activities")
    public ResponseEntity<List<LotteryActivity>> getActiveActivities() {
        try {
            List<LotteryActivity> activities = activityMapper.findActiveActivities(LocalDateTime.now());
            return ResponseEntity.ok(activities);
        } catch (Exception e) {
            log.error("获取活动列表失败", e);
            return ResponseEntity.status(500).build();
        }
    }

    /**
     * 获取活动详情
     * @param activityId 活动ID
     * @return 活动详情
     */
    @GetMapping("/activities/{activityId}")
    public ResponseEntity<LotteryActivity> getActivityDetail(@PathVariable Long activityId) {
        try {
            LotteryActivity activity = activityMapper.findActiveActivityById(activityId, LocalDateTime.now());
            if (activity != null) {
                return ResponseEntity.ok(activity);
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (Exception e) {
            log.error("获取活动详情失败: activityId={}", activityId, e);
            return ResponseEntity.status(500).build();
        }
    }

    /**
     * 获取活动奖品列表
     * @param activityId 活动ID
     * @return 奖品列表
     */
    @GetMapping("/activities/{activityId}/products")
    public ResponseEntity<List<Product>> getActivityProducts(@PathVariable Long activityId) {
        try {
            List<Product> products = productMapper.findByActivityIdOrderBySortOrderAsc(activityId);
            return ResponseEntity.ok(products);
        } catch (Exception e) {
            log.error("获取活动奖品列表失败: activityId={}", activityId, e);
            return ResponseEntity.status(500).build();
        }
    }

    /**
     * 获取用户抽奖记录
     * @param userId 用户ID
     * @param activityId 活动ID（可选）
     * @return 抽奖记录列表
     */
    @GetMapping("/records")
    public ResponseEntity<List<UserLotteryRecord>> getUserLotteryRecords(
            @RequestParam Long userId,
            @RequestParam(required = false) Long activityId) {
        try {
            List<UserLotteryRecord> records = lotteryService.getUserLotteryRecords(userId, activityId);
            return ResponseEntity.ok(records);
        } catch (Exception e) {
            log.error("获取用户抽奖记录失败: userId={}, activityId={}", userId, activityId, e);
            return ResponseEntity.status(500).build();
        }
    }

    /**
     * 获取活动统计信息
     * @param activityId 活动ID
     * @return 统计信息
     */
    @GetMapping("/activities/{activityId}/statistics")
    public ResponseEntity<LotteryService.ActivityStatistics> getActivityStatistics(@PathVariable Long activityId) {
        try {
            LotteryService.ActivityStatistics statistics = lotteryService.getActivityStatistics(activityId);
            return ResponseEntity.ok(statistics);
        } catch (Exception e) {
            log.error("获取活动统计信息失败: activityId={}", activityId, e);
            return ResponseEntity.status(500).build();
        }
    }

    /**
     * 获取补偿任务统计信息
     * @return 任务统计信息
     */
    @GetMapping("/compensation/statistics")
    public ResponseEntity<CompensationTaskService.TaskStatistics> getCompensationTaskStatistics() {
        try {
            CompensationTaskService.TaskStatistics statistics = compensationTaskService.getTaskStatistics();
            return ResponseEntity.ok(statistics);
        } catch (Exception e) {
            log.error("获取补偿任务统计信息失败", e);
            return ResponseEntity.status(500).build();
        }
    }

    /**
     * 健康检查接口
     * @return 健康状态
     */
    @GetMapping("/health")
    public ResponseEntity<String> healthCheck() {
        return ResponseEntity.ok("OK");
    }

    /**
     * 获取客户端真实IP地址
     * @param request HTTP请求
     * @return 客户端IP
     */
    private String getClientIp(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty() && !"unknown".equalsIgnoreCase(xForwardedFor)) {
            return xForwardedFor.split(",")[0].trim();
        }

        String xRealIp = request.getHeader("X-Real-IP");
        if (xRealIp != null && !xRealIp.isEmpty() && !"unknown".equalsIgnoreCase(xRealIp)) {
            return xRealIp;
        }

        return request.getRemoteAddr();
    }
}