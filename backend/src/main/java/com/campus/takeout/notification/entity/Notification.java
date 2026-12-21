package com.campus.takeout.notification.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 站内消息通知。对应 docs/migrations/2026-12-21-notification.sql 的 notification 表。
 * 学生端/商家端共用一张表，按 user_id 路由，红点提示依据 is_read 统计未读数量。
 */
@Data
@TableName("notification")
public class Notification {

    /** 通知类型常量，与前端文案/图标映射保持一致。 */
    public static final String TYPE_NEW_ORDER = "NEW_ORDER";
    public static final String TYPE_ORDER_ACCEPTED = "ORDER_ACCEPTED";
    public static final String TYPE_ORDER_REJECTED = "ORDER_REJECTED";
    public static final String TYPE_ORDER_PREPARING = "ORDER_PREPARING";
    public static final String TYPE_ORDER_COMPLETED = "ORDER_COMPLETED";
    public static final String TYPE_NEW_REVIEW = "NEW_REVIEW";
    public static final String TYPE_REVIEW_REPLIED = "REVIEW_REPLIED";

    /** 关联业务类型。 */
    public static final String REF_ORDER = "order";
    public static final String REF_REVIEW = "review";

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 接收用户（sys_user.id） */
    private Long userId;

    /** 通知类型 */
    private String type;

    /** 标题 */
    private String title;

    /** 内容 */
    private String content;

    /** 关联业务类型 order/review */
    private String refType;

    /** 关联业务 id */
    private Long refId;

    /** 是否已读 0 未读 1 已读 */
    @TableField("is_read")
    private Integer isRead;

    private LocalDateTime createTime;
}