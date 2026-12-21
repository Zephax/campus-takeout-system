package com.campus.takeout.report.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 店铺举报实体。对应 docs/migrations/2026-12-21-shop-report.sql 的 shop_report 表。
 * <p>
 * 学生对店铺提交举报（含图片），管理员端审核后置为已处理 / 驳回；
 * 图片沿用评价图片的存储方式（JSON 数组 + 压缩后 dataURL）。
 */
@Data
@TableName("shop_report")
public class ShopReport {

    /** 举报类型：食品安全 */
    public static final String TYPE_FOOD_SAFETY = "FOOD_SAFETY";
    /** 举报类型：商品质量 */
    public static final String TYPE_QUALITY = "QUALITY";
    /** 举报类型：卫生问题 */
    public static final String TYPE_HYGIENE = "HYGIENE";
    /** 举报类型：服务态度 */
    public static final String TYPE_SERVICE = "SERVICE";
    /** 举报类型：其他 */
    public static final String TYPE_OTHER = "OTHER";

    /** 审核状态：待审核 */
    public static final String STATUS_PENDING = "PENDING";
    /** 审核状态：举报成立（已处理） */
    public static final String STATUS_HANDLED = "HANDLED";
    /** 审核状态：驳回举报 */
    public static final String STATUS_DISMISSED = "DISMISSED";

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 被举报店铺 shop.id */
    private Long shopId;

    /** 举报人 sys_user.id */
    private Long reporterId;

    /** 举报类型 */
    private String type;

    /** 举报原因描述 */
    private String reason;

    /** 举报图片（JSON 数组，压缩后 dataURL） */
    private String images;

    /** 审核状态 PENDING / HANDLED / DISMISSED */
    private String status;

    /** 处理人 sys_user.id（管理员） */
    private Long handlerId;

    /** 处理说明 */
    private String handleNote;

    /** 处理时间 */
    private LocalDateTime handleTime;

    private LocalDateTime createTime;
}