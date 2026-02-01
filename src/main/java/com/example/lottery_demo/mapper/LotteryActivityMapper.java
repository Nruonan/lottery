package com.example.lottery_demo.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.lottery_demo.entity.LotteryActivity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 抽奖活动Mapper
 */
@Mapper
public interface LotteryActivityMapper extends BaseMapper<LotteryActivity> {

    /**
     * 查找正在进行的活动
     * @param currentTime 当前时间
     * @return 正在进行的活动列表
     */
    @Select("SELECT * FROM t_lottery_activity WHERE status = 1 AND " +
            "start_time <= #{currentTime} AND end_time >= #{currentTime} " +
            "ORDER BY create_time DESC")
    List<LotteryActivity> findActiveActivities(@Param("currentTime") LocalDateTime currentTime);

    /**
     * 根据ID查找正在进行的活动
     * @param id 活动ID
     * @param currentTime 当前时间
     * @return 活动
     */
    @Select("SELECT * FROM t_lottery_activity WHERE id = #{id} AND status = 1 AND " +
            "start_time <= #{currentTime} AND end_time >= #{currentTime}")
    LotteryActivity findActiveActivityById(@Param("id") Long id, @Param("currentTime") LocalDateTime currentTime);

    /**
     * 查找指定状态的活动
     * @param status 状态
     * @return 活动列表
     */
    @Select("SELECT * FROM t_lottery_activity WHERE status = #{status} ORDER BY create_time DESC")
    List<LotteryActivity> findByStatusOrderByCreateTimeDesc(@Param("status") Integer status);

    /**
     * 统计活动总数
     * @return 活动总数
     */
    @Select("SELECT COUNT(1) FROM t_lottery_activity")
    long count();
}