package com.campus.takeout.product.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.takeout.product.entity.Product;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 菜品 Mapper。
 */
@Mapper
public interface ProductMapper extends BaseMapper<Product> {

    /**
     * 原子扣减库存并累加销量：库存不足或已下架时更新 0 行，由调用方抛业务异常回滚事务。
     * 条件更新本身就是并发下的最终防线，不需要先 select 再加锁。
     */
    @Update("UPDATE product SET stock = stock - #{quantity}, sales = sales + #{quantity} "
            + "WHERE id = #{productId} AND stock >= #{quantity} AND status = 1")
    int deductStock(@Param("productId") Long productId, @Param("quantity") int quantity);

    /**
     * 取消订单时回补库存并回退销量。sales 用 GREATEST 兜底，避免异常数据变成负数。
     */
    @Update("UPDATE product SET stock = stock + #{quantity}, sales = GREATEST(sales - #{quantity}, 0) "
            + "WHERE id = #{productId}")
    int restoreStock(@Param("productId") Long productId, @Param("quantity") int quantity);
}
