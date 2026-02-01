package com.example.lottery_demo.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.lottery_demo.entity.Product;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 产品Mapper
 */
@Mapper
public interface ProductMapper extends BaseMapper<Product> {

    /**
     * 根据活动ID查找可用的产品（有库存且状态正常）
     * @param activityId 活动ID
     * @return 产品列表
     */
    @Select("SELECT * FROM t_product WHERE activity_id = #{activityId} AND " +
            "status = 1 AND remaining_stock > 0 ORDER BY sort_order ASC")
    List<Product> findAvailableProductsByActivityId(@Param("activityId") Long activityId);

    /**
     * 根据活动ID查找所有产品
     * @param activityId 活动ID
     * @return 产品列表
     */
    @Select("SELECT * FROM t_product WHERE activity_id = #{activityId} ORDER BY sort_order ASC")
    List<Product> findByActivityIdOrderBySortOrderAsc(@Param("activityId") Long activityId);

    /**
     * 根据ID和活动ID查找产品
     * @param id 产品ID
     * @param activityId 活动ID
     * @return 产品
     */
    @Select("SELECT * FROM t_product WHERE id = #{id} AND activity_id = #{activityId}")
    Product findByIdAndActivityId(@Param("id") Long id, @Param("activityId") Long activityId);

    /**
     * 查找有库存的产品
     * @param activityId 活动ID
     * @return 产品列表
     */
    @Select("SELECT * FROM t_product WHERE activity_id = #{activityId} AND " +
            "status = 1 AND remaining_stock > 0")
    List<Product> findProductsWithStock(@Param("activityId") Long activityId);

    /**
     * 统计活动下的产品总数
     * @param activityId 活动ID
     * @return 产品总数
     */
    @Select("SELECT COUNT(*) FROM t_product WHERE activity_id = #{activityId}")
    long countByActivityId(@Param("activityId") Long activityId);

    /**
     * 统计活动下有库存的产品数
     * @param activityId 活动ID
     * @return 有库存的产品数
     */
    @Select("SELECT COUNT(*) FROM t_product WHERE activity_id = #{activityId} AND " +
            "status = 1 AND remaining_stock > 0")
    long countAvailableProductsByActivityId(@Param("activityId") Long activityId);

    /**
     * 只更新库存字段，避免覆盖其他字段
     * @param productId 产品ID
     * @param remainingStock 剩余库存
     * @return 更新行数
     */
    @Update("UPDATE t_product SET remaining_stock = #{remainingStock}, update_time = NOW() WHERE id = #{productId}")
    int updateStockOnly(@Param("productId") Long productId, @Param("remainingStock") Integer remainingStock);
}