package com.campus.takeout.shop.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 店铺实体。对应 docs/database.sql 的 shop。
 */
@Data
@TableName("shop")
public class Shop {

    public static final String STATUS_OPEN = "OPEN";
    public static final String STATUS_CLOSED = "CLOSED";

    public static final String ADMIN_CONTROL_NORMAL = "NORMAL";
    public static final String ADMIN_CONTROL_FORCE_CLOSED = "FORCE_CLOSED";

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属商家 */
    private Long merchantId;

    private String shopName;

    private String description;

    private String logo;

    private String address;

    /** OPEN / CLOSED */
    private String businessStatus;

    /** NORMAL / FORCE_CLOSED */
    private String adminControlStatus;

    /** 管理员强制关闭原因 */
    private String adminControlReason;

    /** 是否支持商家配送：数据库 TINYINT 1/0，映射为 Boolean */
    private Boolean deliveryEnabled;

    /** 是否支持到店自取：数据库 TINYINT 1/0，映射为 Boolean */
    private Boolean pickupEnabled;

    /** 配送费，金额一律用 BigDecimal */
    private BigDecimal deliveryFee;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
