package com.example.lottery_demo.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.lottery_demo.entity.UserLotteryRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户抽奖记录Mapper
 */
@Mapper
public interface UserLotteryRecordMapper extends BaseMapper<UserLotteryRecord> {

    /**
     * 根据请求ID查找记录（用于幂等性控制）
     * @param requestId 请求ID
     * @return 抽奖记录
     */
    @Select("SELECT * FROM t_user_lottery_record WHERE request_id = #{requestId}")
    UserLotteryRecord findByRequestId(@Param("requestId") String requestId);

    /**
     * 统计用户在指定活动中的抽奖次数
     * @param userId 用户ID
     * @param activityId 活动ID
     * @return 抽奖次数
     */
    @Select("SELECT COUNT(*) FROM t_user_lottery_record WHERE user_id = #{userId} AND activity_id = #{activityId}")
    long countByUserIdAndActivityId(@Param("userId") Long userId, @Param("activityId") Long activityId);

    /**
     * 统计用户在指定活动中的中奖次数
     * @param userId 用户ID
     * @param activityId 活动ID
     * @return 中奖次数
     */
    @Select("SELECT COUNT(*) FROM t_user_lottery_record WHERE user_id = #{userId} AND " +
            "activity_id = #{activityId} AND is_winner = 1")
    long countWinRecordsByUserIdAndActivityId(@Param("userId") Long userId, @Param("activityId") Long activityId);

    /**
     * 查找用户的抽奖记录（分页）
     * @param page 分页对象
     * @param userId 用户ID
     * @return 抽奖记录分页结果
     */
    @Select("SELECT * FROM t_user_lottery_record WHERE user_id = #{userId} ORDER BY lottery_time DESC")
    Page<UserLotteryRecord> findByUserIdOrderByLotteryTimeDesc(Page<UserLotteryRecord> page, @Param("userId") Long userId);

    /**
     * 查找用户在指定活动中的抽奖记录（分页）
     * @param page 分页对象
     * @param userId 用户ID
     * @param activityId 活动ID
     * @return 抽奖记录分页结果
     */
    @Select("SELECT * FROM t_user_lottery_record WHERE user_id = #{userId} AND activity_id = #{activityId} " +
            "ORDER BY lottery_time DESC")
    Page<UserLotteryRecord> findByUserIdAndActivityIdOrderByLotteryTimeDesc(Page<UserLotteryRecord> page,
                                                                           @Param("userId") Long userId,
                                                                           @Param("activityId") Long activityId);

    /**
     * 查找指定时间范围内的中奖记录（分页）
     * @param page 分页对象
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 中奖记录分页结果
     */
    @Select("SELECT * FROM t_user_lottery_record WHERE is_winner = 1 AND " +
            "lottery_time >= #{startTime} AND lottery_time <= #{endTime} " +
            "ORDER BY lottery_time DESC")
    Page<UserLotteryRecord> findWinRecordsByTimeRange(Page<UserLotteryRecord> page,
                                                     @Param("startTime") LocalDateTime startTime,
                                                     @Param("endTime") LocalDateTime endTime);

    /**
     * 查找指定产品的中奖记录（分页）
     * @param page 分页对象
     * @param productId 产品ID
     * @return 中奖记录分页结果
     */
    @Select("SELECT * FROM t_user_lottery_record WHERE product_id = #{productId} AND is_winner = 1 " +
            "ORDER BY lottery_time DESC")
    Page<UserLotteryRecord> findWinRecordsByProductId(Page<UserLotteryRecord> page, @Param("productId") Long productId);

    /**
     * 统计活动的总抽奖次数
     * @param activityId 活动ID
     * @return 总抽奖次数
     */
    @Select("SELECT COUNT(*) FROM t_user_lottery_record WHERE activity_id = #{activityId}")
    long countByActivityId(@Param("activityId") Long activityId);

    /**
     * 统计活动的中奖次数
     * @param activityId 活动ID
     * @return 中奖次数
     */
    @Select("SELECT COUNT(*) FROM t_user_lottery_record WHERE activity_id = #{activityId} AND is_winner = 1")
    long countWinRecordsByActivityId(@Param("activityId") Long activityId);

    /**
     * 查找待发放奖品的记录（分页）
     * @param page 分页对象
     * @return 待发放记录分页结果
     */
    @Select("SELECT * FROM t_user_lottery_record WHERE is_winner = 1 AND prize_status = 0 " +
            "ORDER BY lottery_time ASC")
    Page<UserLotteryRecord> findPendingPrizeRecords(Page<UserLotteryRecord> page);

    /**
     * 查找用户最近的抽奖记录
     * @param userId 用户ID
     * @param activityId 活动ID
     * @return 最近的抽奖记录
     */
    @Select("SELECT * FROM t_user_lottery_record WHERE user_id = #{userId} AND activity_id = #{activityId} " +
            "ORDER BY lottery_time DESC LIMIT 1")
    UserLotteryRecord findLatestRecordByUserIdAndActivityId(@Param("userId") Long userId,
                                                           @Param("activityId") Long activityId);

    /**
     * 简化版查询用户抽奖记录（用于兼容原有Service）
     * @param userId 用户ID
     * @param limit 限制数量
     * @return 抽奖记录列表
     */
    @Select("SELECT * FROM t_user_lottery_record WHERE user_id = #{userId} " +
            "ORDER BY lottery_time DESC LIMIT #{limit}")
    List<UserLotteryRecord> findByUserIdOrderByLotteryTimeDescLimit(@Param("userId") Long userId, @Param("limit") int limit);

    /**
     * 简化版查询用户在指定活动中的抽奖记录（用于兼容原有Service）
     * @param userId 用户ID
     * @param activityId 活动ID
     * @param limit 限制数量
     * @return 抽奖记录列表
     */
    @Select("SELECT * FROM t_user_lottery_record WHERE user_id = #{userId} AND activity_id = #{activityId} " +
            "ORDER BY lottery_time DESC LIMIT #{limit}")
    List<UserLotteryRecord> findByUserIdAndActivityIdOrderByLotteryTimeDescLimit(@Param("userId") Long userId,
                                                                                @Param("activityId") Long activityId,
                                                                                @Param("limit") int limit);

    // ========== 数据完整性检查相关方法 ==========

    /**
     * 查找最近的抽奖记录用于完整性检查
     * @param limit 限制数量
     * @return 抽奖记录列表
     */
    @Select("SELECT * FROM t_user_lottery_record ORDER BY create_time DESC LIMIT #{limit}")
    List<UserLotteryRecord> findRecentRecordsForIntegrityCheck(@Param("limit") int limit);

    /**
     * 统计引用不存在用户的记录数量
     * @return 孤立记录数量
     */
    @Select("SELECT COUNT(*) FROM t_user_lottery_record r " +
            "LEFT JOIN t_user u ON r.user_id = u.id " +
            "WHERE u.id IS NULL")
    long countRecordsWithNonExistentUsers();

    /**
     * 统计引用不存在活动的记录数量
     * @return 孤立记录数量
     */
    @Select("SELECT COUNT(*) FROM t_user_lottery_record r " +
            "LEFT JOIN t_lottery_activity a ON r.activity_id = a.id " +
            "WHERE a.id IS NULL")
    long countRecordsWithNonExistentActivities();

    /**
     * 统计引用不存在产品的记录数量（排除未中奖记录）
     * @return 孤立记录数量
     */
    @Select("SELECT COUNT(*) FROM t_user_lottery_record r " +
            "LEFT JOIN t_product p ON r.product_id = p.id " +
            "WHERE r.product_id IS NOT NULL AND p.id IS NULL")
    long countRecordsWithNonExistentProducts();
}