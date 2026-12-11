package com.campus.takeout.cart.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 购物车实体。对应 docs/database.sql 的 cart。
 * 一个用户 + 一个店铺 对应一个购物车（数据库唯一键 uk_user_shop）。
 */
@Data
@TableName("cart")
public class Cart {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long shopId;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
