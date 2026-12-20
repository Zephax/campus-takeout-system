package com.campus.takeout.statistics.mapper;

import com.campus.takeout.statistics.dto.HotProduct;
import com.campus.takeout.statistics.dto.MerchantOverview;
import com.campus.takeout.statistics.dto.SalesPoint;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.util.List;

/**
 * 经营统计聚合 SQL。
 * <p>
 * 商家归属统一用 merchant.user_id → shop.merchant_id 关联，避免在 Controller 层
 * 依赖尚未落地的 merchant 模块；金额以 orders.pay_amount / order_item.subtotal 为准。
 * 已取消、已拒单订单不计入销售额与热销统计。
 */
@Mapper
public interface StatisticsMapper {

    /** 当前用户是否已开通商家主体 */
    @Select("SELECT COUNT(*) FROM merchant WHERE user_id = #{userId}")
    int countMerchantByUser(@Param("userId") Long userId);

    /**
     * 经营概览：一次扫描订单表算出今日销售额、今日订单量、待接单、已完成。
     * COUNT(CASE WHEN ... THEN 1 END) 只统计非 NULL 行，比 SUM(1/0) 更直观。
     */
    @Select("""
            SELECT
              COALESCE(SUM(CASE WHEN o.pay_status = 'PAID'
                                 AND o.create_time >= CURDATE()
                                 AND o.order_status NOT IN ('CANCELLED', 'REJECTED')
                            THEN o.pay_amount ELSE 0 END), 0) AS todaySales,
              COUNT(CASE WHEN o.create_time >= CURDATE()
                          AND o.order_status NOT IN ('CANCELLED', 'REJECTED')
                         THEN 1 END) AS todayOrders,
              COUNT(CASE WHEN o.order_status = 'PENDING_ACCEPT' THEN 1 END) AS pendingOrders,
              COUNT(CASE WHEN o.order_status = 'COMPLETED' THEN 1 END) AS completedOrders
            FROM orders o
            JOIN shop s ON s.id = o.shop_id
            JOIN merchant m ON m.id = s.merchant_id
            WHERE m.user_id = #{userId}
            """)
    MerchantOverview selectOverview(@Param("userId") Long userId);

    /** 热销第一名的菜名；无已支付订单时返回 null */
    @Select("""
            SELECT oi.product_name
            FROM order_item oi
            JOIN orders o ON o.id = oi.order_id
            JOIN shop s ON s.id = o.shop_id
            JOIN merchant m ON m.id = s.merchant_id
            WHERE m.user_id = #{userId}
              AND o.pay_status = 'PAID'
              AND o.order_status NOT IN ('CANCELLED', 'REJECTED')
            GROUP BY oi.product_id, oi.product_name
            ORDER BY SUM(oi.quantity) DESC, SUM(oi.subtotal) DESC
            LIMIT 1
            """)
    String selectHotProductName(@Param("userId") Long userId);

    /**
     * 销售趋势：按天聚合已支付订单，只返回有数据的日期，缺失日期由 Service 补 0。
     * 日期列别名必须与 SalesPoint.date 同名，否则 MyBatis 自动映射会得到 null。
     */
    @Select("""
            SELECT DATE_FORMAT(o.create_time, '%Y-%m-%d') AS `date`,
                   COALESCE(SUM(o.pay_amount), 0) AS salesAmount,
                   COUNT(*) AS orderCount
            FROM orders o
            JOIN shop s ON s.id = o.shop_id
            JOIN merchant m ON m.id = s.merchant_id
            WHERE m.user_id = #{userId}
              AND o.pay_status = 'PAID'
              AND o.order_status NOT IN ('CANCELLED', 'REJECTED')
              AND o.create_time >= #{startDate}
            GROUP BY DATE_FORMAT(o.create_time, '%Y-%m-%d')
            ORDER BY `date`
            """)
    List<SalesPoint> selectSales(@Param("userId") Long userId, @Param("startDate") LocalDate startDate);

    /** 热销菜品 TopN：按销量降序，销量相同按销售额降序 */
    @Select("""
            SELECT oi.product_id AS productId,
                   oi.product_name AS name,
                   SUM(oi.quantity) AS sales,
                   COALESCE(SUM(oi.subtotal), 0) AS amount
            FROM order_item oi
            JOIN orders o ON o.id = oi.order_id
            JOIN shop s ON s.id = o.shop_id
            JOIN merchant m ON m.id = s.merchant_id
            WHERE m.user_id = #{userId}
              AND o.pay_status = 'PAID'
              AND o.order_status NOT IN ('CANCELLED', 'REJECTED')
            GROUP BY oi.product_id, oi.product_name
            ORDER BY sales DESC, amount DESC
            LIMIT #{limit}
            """)
    List<HotProduct> selectHotProducts(@Param("userId") Long userId, @Param("limit") int limit);
}
