package com.campus.takeout.category.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 菜品分类实体。对应 docs/database.sql 的 category。
 * 学生端接口不直接暴露分类，仅用于菜品列表按分类 sort 排序。
 */
@Data
@TableName("category")
public class Category {

    /** 状态：1 启用 */
    public static final int STATUS_ENABLED = 1;

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long shopId;

    private String name;

    /** 排序值，越小越靠前 */
    private Integer sort;

    /** 1 启用 0 停用 */
    private Integer status;

    private LocalDateTime createTime;
}
