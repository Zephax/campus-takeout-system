package com.campus.takeout.order.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 评价视图：按订单聚合，一单一条，包含菜品逐项评分、整单文字与商家回复。
 * <p>
 * review 表按菜品逐行存储，本视图将同一订单的多条菜品记录聚合成一个对象，
 * 方便学生端店铺详情与商家端评价管理列表直接展示。
 */
@Data
public class ReviewView {

    private Long orderId;

    private String orderNo;

    private Long shopId;

    /** 店铺名称（供学生端「我的评价」跨店铺展示） */
    private String shopName;

    private Long userId;

    /** 评价用户昵称（取自 sys_user.nickname） */
    private String userNickname;

    /** 评价时间（该订单最早一条评价的创建时间） */
    private LocalDateTime createTime;

    /** 整单文字评价 */
    private String content;

    /** 评价图片（dataURL 列表，可为空） */
    private List<String> images;

    /** 商家回复内容，为空表示未回复 */
    private String reply;

    /** 商家回复时间 */
    private LocalDateTime replyTime;

    /** 菜品逐项评分 */
    private List<ItemRating> items;

    @Data
    public static class ItemRating {

        private Long productId;

        /** 下单时菜品名称快照（取自 order_item） */
        private String productName;

        private Integer rating;
    }
}