package com.example.lottery_demo.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.lottery_demo.entity.StockChangeLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 库存变更日志Mapper
 */
@Mapper
public interface StockChangeLogMapper extends BaseMapper<StockChangeLog> {

    /**
     * 查询指定时间范围内的库存变更日志
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 库存变更日志列表
     */
    @Select("SELECT * FROM t_stock_change_log WHERE create_time >= #{startTime} AND create_time <= #{endTime} ORDER BY create_time DESC")
    List<StockChangeLog> findByTimeRange(LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 查询指定产品的库存变更日志
     * @param productId 产品ID
     * @return 库存变更日志列表
     */
    @Select("SELECT * FROM t_stock_change_log WHERE product_id = #{productId} ORDER BY create_time DESC LIMIT 100")
    List<StockChangeLog> findByProductId(Long productId);
}