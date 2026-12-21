package com.campus.takeout.favorite.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 收藏实体。对应 docs/migrations/2026-12-21-favorite.sql 的 favorite。
 * 一个用户对同一目标（店铺/菜品）只保留一条收藏记录（数据库唯一键 uk_user_target）。
 */
@Data
@TableName("favorite")
public class Favorite {

    public static final String TARGET_SHOP = "SHOP";
    public static final String TARGET_PRODUCT = "PRODUCT";

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    /** 收藏目标类型：SHOP / PRODUCT */
    private String targetType;

    /** 收藏目标 id：店铺 shop.id / 菜品 product.id */
    private Long targetId;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}