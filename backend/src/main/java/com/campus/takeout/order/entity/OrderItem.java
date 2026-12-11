package com.campus.takeout.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单商品明细（下单时快照）。对应 docs/database.sql 的 order_item。
 * 名称、图片、单价、小计都冗余保存，菜品后续改价/改名不影响历史订单。
 */
@Data
@TableName("order_item")
public class OrderItem {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long orderId;

    private Long productId;

    /** 下单时菜品名称快照 */
    private String productName;

    /** 下单时菜品图片快照 */
    private String productImage;

    /** 下单时单价快照 */
    private BigDecimal price;

    private Integer quantity;

    /** 小计 = price × quantity */
    private BigDecimal subtotal;

    private LocalDateTime createTime;
}
