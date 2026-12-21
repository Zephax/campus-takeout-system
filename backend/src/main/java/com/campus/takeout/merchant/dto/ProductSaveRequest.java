package com.campus.takeout.merchant.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 商家新增/修改菜品请求体。
 * <p>
 * shopId 不接收：店铺归属一律由后端按 JWT userId → merchant → shop 解析，不信任前端传值。
 * 金额与库存以后端校验为准，前端不参与计算。
 * spicyLevel 缺省视为 0（不辣），仅允许 0-3。
 */
@Data
public class ProductSaveRequest {

    @NotBlank(message = "菜品名称不能为空")
    @Size(max = 100, message = "菜品名称最长 100 字")
    private String name;

    @NotNull(message = "请选择菜品分类")
    private Long categoryId;

    @Size(max = 500, message = "菜品介绍最长 500 字")
    private String description;

    /** 图片地址（dataURL 或文件地址），可空；压缩后的 Base64 dataURL 可超过 255 字符 */
    @Size(max = 2_000_000, message = "图片数据过大，请更换更小的图片")
    private String image;

    @Min(value = 0, message = "辣度取值不合法")
    @Max(value = 3, message = "辣度取值不合法")
    private Integer spicyLevel;

    @NotNull(message = "价格不能为空")
    @DecimalMin(value = "0.01", message = "价格必须大于 0")
    private BigDecimal price;

    @NotNull(message = "库存不能为空")
    @Min(value = 0, message = "库存不能为负数")
    private Integer stock;

    /** 1 上架 0 下架，缺省 1 */
    @Min(value = 0, message = "状态取值不合法")
    @Max(value = 1, message = "状态取值不合法")
    private Integer status;
}