package com.campus.takeout.product.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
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

    /** 辣度：0 不辣 */
    public static final int SPICY_NONE = 0;

    /** 辣度：1 微辣 */
    public static final int SPICY_MILD = 1;

    /** 辣度：2 中辣 */
    public static final int SPICY_MEDIUM = 2;

    /** 辣度：3 超辣 */
    public static final int SPICY_HOT = 3;

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long shopId;

    private Long categoryId;

    private String name;

    private String description;

    private String image;

    /** 辣度：0不辣 1微辣 2中辣 3超辣，默认 0 */
    private Integer spicyLevel;

    /** 单价，金额一律用 BigDecimal */
    private BigDecimal price;

    private Integer stock;

    /** 累计销量，下单时与库存一起原子增减 */
    private Integer sales;

    /** 1 上架 0 下架 */
    private Integer status;

    /** 分类名称：非表字段，列表联查填充，仅用于展示 */
    @TableField(exist = false)
    private String categoryName;

    /** 平均评分（review 表按菜品聚合，非表字段） */
    @TableField(exist = false)
    private Double avgRating;

    /** 评价条数（review 表按菜品聚合，非表字段） */
    @TableField(exist = false)
    private Long reviewCount;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}