package com.campus.takeout.product.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 菜品实体。对应 docs/database.sql 的 product。
 * 价格用 BigDecimal，库存/销量用 Integer。
 */
@Data
@TableName("product")
public class Product {

    /** 状态：1 上架 */
    public static final int STATUS_ON_SHELF = 1;

    /** 状态：0 下架 */
    public static final int STATUS_OFF_SHELF = 0;

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long shopId;

    private Long categoryId;

    private String name;

    private String description;

    private String image;

    /** 单价，金额一律用 BigDecimal */
    private BigDecimal price;

    private Integer stock;

    /** 累计销量，下单时与库存一起原子增减 */
    private Integer sales;

    /** 1 上架 0 下架 */
    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
