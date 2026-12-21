package com.campus.takeout.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 订单评价。对应 docs/database.sql 的 review 表。
 * 基础评价按菜品逐项写入（product_id 非空），AI 推荐会按 product_id 聚合平均分。
 */
@Data
@TableName("review")
public class Review {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关联 orders.id */
    private Long orderId;

    /** 评价用户 */
    private Long userId;

    /** 评价菜品 */
    private Long productId;

    /** 所属店铺 */
    private Long shopId;

    /** 评分 1-5 */
    private Integer rating;

    /** 评价内容（整单文字，写入每条菜品记录） */
    private String content;

    /** 评价图片（JSON 数组，每项为压缩后的 dataURL，整单共享写入每条菜品记录） */
    private String images;

    /** 商家回复内容（为空表示未回复） */
    private String reply;

    /** 商家回复时间 */
    private LocalDateTime replyTime;

    private LocalDateTime createTime;
}