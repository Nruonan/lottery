package com.example.lottery_demo.service;

import com.example.lottery_demo.entity.LotteryActivity;
import com.example.lottery_demo.entity.Product;
import com.example.lottery_demo.entity.User;
import com.example.lottery_demo.mapper.LotteryActivityMapper;
import com.example.lottery_demo.mapper.ProductMapper;
import com.example.lottery_demo.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 数据初始化服务
 * 用于创建测试数据
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DataInitService implements CommandLineRunner {

    private final UserMapper userMapper;
    private final LotteryActivityMapper activityMapper;
    private final ProductMapper productMapper;
    private final RedisService redisService;

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        try {
            log.info("开始初始化测试数据");

            // 初始化用户数据
            initUsers();

            // 初始化活动数据
            initActivities();

            // 初始化产品数据
            initProducts();

            // 初始化Redis库存
            initRedisStock();

            log.info("测试数据初始化完成");
        } catch (Exception e) {
            log.error("初始化测试数据失败", e);
        }
    }

    /**
     * 初始化用户数据
     */
    private void initUsers() {
        if (userMapper.count() > 0) {
            log.info("用户数据已存在，跳过初始化");
            return;
        }

        User user1 = new User();
        user1.setUsername("testuser1");
        user1.setPhone("13800138001");
        user1.setEmail("testuser1@example.com");
        user1.setNickname("测试用户1");
        user1.setStatus(1);

        User user2 = new User();
        user2.setUsername("testuser2");
        user2.setPhone("13800138002");
        user2.setEmail("testuser2@example.com");
        user2.setNickname("测试用户2");
        user2.setStatus(1);

        User user3 = new User();
        user3.setUsername("testuser3");
        user3.setPhone("13800138003");
        user3.setEmail("testuser3@example.com");
        user3.setNickname("测试用户3");
        user3.setStatus(1);

        // 使用MyBatis-Plus的批量插入
        userMapper.insert(user1);
        userMapper.insert(user2);
        userMapper.insert(user3);
        log.info("初始化用户数据完成，创建了3个测试用户");
    }

    /**
     * 初始化活动数据
     */
    private void initActivities() {
        if (activityMapper.count() > 0) {
            log.info("活动数据已存在，跳过初始化");
            return;
        }

        LotteryActivity activity = new LotteryActivity();
        activity.setActivityName("新年抽奖活动");
        activity.setActivityDesc("参与新年抽奖，赢取丰厚奖品！每人每天最多可抽奖3次。");
        activity.setStartTime(LocalDateTime.now().minusDays(1));
        activity.setEndTime(LocalDateTime.now().plusDays(30));
        activity.setStatus(1);
        activity.setMaxDrawCount(3);
        activity.setTotalCount(0);

        activityMapper.insert(activity);
        log.info("初始化活动数据完成，创建了1个测试活动");
    }

    /**
     * 初始化产品数据
     */
    private void initProducts() {
        if (productMapper.selectCount(null) > 0) {
            log.info("产品数据已存在，跳过初始化");
            return;
        }

        // 获取活动ID
        List<LotteryActivity> activities = activityMapper.selectList(null);
        if (activities.isEmpty()) {
            log.warn("没有找到活动，无法初始化产品数据");
            return;
        }
        Long activityId = activities.get(0).getId();

        // 创建奖品
        Product product1 = new Product();
        product1.setActivityId(activityId);
        product1.setProductName("iPhone 15 Pro");
        product1.setProductDesc("苹果iPhone 15 Pro 256GB 深空黑色");
        product1.setProductType(1); // 实物
        product1.setProductValue(new BigDecimal("8999.00"));
        product1.setTotalStock(2);
        product1.setRemainingStock(2);
        product1.setWinProbability(new BigDecimal("0.001000")); // 0.1%中奖率
        product1.setSortOrder(1);
        product1.setStatus(1);

        Product product2 = new Product();
        product2.setActivityId(activityId);
        product2.setProductName("华为MatePad Pro");
        product2.setProductDesc("华为MatePad Pro 12.6英寸平板电脑");
        product2.setProductType(1); // 实物
        product2.setProductValue(new BigDecimal("4999.00"));
        product2.setTotalStock(5);
        product2.setRemainingStock(5);
        product2.setWinProbability(new BigDecimal("0.005000")); // 0.5%中奖率
        product2.setSortOrder(2);
        product2.setStatus(1);

        Product product3 = new Product();
        product3.setActivityId(activityId);
        product3.setProductName("100元优惠券");
        product3.setProductDesc("全场通用100元优惠券，满500可用");
        product3.setProductType(3); // 优惠券
        product3.setProductValue(new BigDecimal("100.00"));
        product3.setTotalStock(100);
        product3.setRemainingStock(100);
        product3.setWinProbability(new BigDecimal("0.050000")); // 5%中奖率
        product3.setSortOrder(3);
        product3.setStatus(1);

        Product product4 = new Product();
        product4.setActivityId(activityId);
        product4.setProductName("50积分");
        product4.setProductDesc("50积分奖励，可用于商城消费");
        product4.setProductType(4); // 积分
        product4.setProductValue(new BigDecimal("50.00"));
        product4.setTotalStock(1000);
        product4.setRemainingStock(1000);
        product4.setWinProbability(new BigDecimal("0.100000")); // 10%中奖率
        product4.setSortOrder(4);
        product4.setStatus(1);

        Product product5 = new Product();
        product5.setActivityId(activityId);
        product5.setProductName("谢谢参与");
        product5.setProductDesc("谢谢参与，下次再来");
        product5.setProductType(2); // 虚拟物品
        product5.setProductValue(BigDecimal.ZERO);
        product5.setTotalStock(999999);
        product5.setRemainingStock(999999);
        product5.setWinProbability(new BigDecimal("0.844000")); // 84.4%概率（保证总概率为100%）
        product5.setSortOrder(5);
        product5.setStatus(1);

        // 使用MyBatis-Plus的插入方法
        productMapper.insert(product1);
        productMapper.insert(product2);
        productMapper.insert(product3);
        productMapper.insert(product4);
        productMapper.insert(product5);
        log.info("初始化产品数据完成，创建了5个测试产品");
    }

    /**
     * 初始化Redis库存
     */
    private void initRedisStock() {
        try {
            List<Product> products = productMapper.selectList(null);
            for (Product product : products) {
                redisService.initStock(product.getId(), product.getRemainingStock());
            }
            log.info("初始化Redis库存完成，同步了{}个产品的库存", products.size());
        } catch (Exception e) {
            log.error("初始化Redis库存失败", e);
        }
    }
}