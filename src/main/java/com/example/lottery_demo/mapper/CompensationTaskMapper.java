package com.example.lottery_demo.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.lottery_demo.entity.CompensationTask;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;

/**
 * 补偿任务Mapper
 */
@Mapper
public interface CompensationTaskMapper extends BaseMapper<CompensationTask> {

    /**
     * 根据任务类型和业务ID查找任务
     * @param taskType 任务类型
     * @param businessId 业务ID
     * @return 补偿任务
     */
    @Select("SELECT * FROM t_compensation_task WHERE task_type = #{taskType} AND business_id = #{businessId}")
    CompensationTask findByTaskTypeAndBusinessId(@Param("taskType") String taskType, @Param("businessId") String businessId);

    /**
     * 查找待重试的任务（分页）
     * @param page 分页对象
     * @param currentTime 当前时间
     * @return 待重试任务分页结果
     */
    @Select("SELECT * FROM t_compensation_task WHERE status = 0 AND " +
            "(next_retry_time IS NULL OR next_retry_time <= #{currentTime}) AND " +
            "retry_count < max_retry_count ORDER BY create_time ASC")
    Page<CompensationTask> findPendingRetryTasks(Page<CompensationTask> page, @Param("currentTime") LocalDateTime currentTime);

    /**
     * 查找失败的任务（分页）
     * @param page 分页对象
     * @return 失败任务分页结果
     */
    @Select("SELECT * FROM t_compensation_task WHERE status = 3 AND " +
            "retry_count >= max_retry_count ORDER BY update_time DESC")
    Page<CompensationTask> findFailedTasks(Page<CompensationTask> page);

    /**
     * 根据状态统计任务数量
     * @param status 状态
     * @return 任务数量
     */
    @Select("SELECT COUNT(*) FROM t_compensation_task WHERE status = #{status}")
    long countByStatus(@Param("status") Integer status);

    /**
     * 删除指定时间之前已完成的任务
     * @param expireTime 过期时间
     * @return 删除数量
     */
    @Delete("DELETE FROM t_compensation_task WHERE status = 2 AND complete_time < #{expireTime}")
    int deleteCompletedTasksBefore(@Param("expireTime") LocalDateTime expireTime);

    /**
     * 查找指定时间范围内的任务（分页）
     * @param page 分页对象
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 任务分页结果
     */
    @Select("SELECT * FROM t_compensation_task WHERE create_time >= #{startTime} AND create_time <= #{endTime} " +
            "ORDER BY create_time DESC")
    Page<CompensationTask> findTasksByTimeRange(Page<CompensationTask> page,
                                               @Param("startTime") LocalDateTime startTime,
                                               @Param("endTime") LocalDateTime endTime);

    /**
     * 根据任务类型查找任务（分页）
     * @param page 分页对象
     * @param taskType 任务类型
     * @return 任务分页结果
     */
    @Select("SELECT * FROM t_compensation_task WHERE task_type = #{taskType} ORDER BY create_time DESC")
    Page<CompensationTask> findByTaskTypeOrderByCreateTimeDesc(Page<CompensationTask> page, @Param("taskType") String taskType);
}