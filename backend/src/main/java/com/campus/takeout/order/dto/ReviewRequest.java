package com.campus.takeout.order.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 提交订单评价请求：按菜品逐项打分 + 整单文字评价（选填）。
 */
@Data
public class ReviewRequest {

    /** 整单文字评价（选填），写入每条菜品评价记录 */
    @Size(max = 500, message = "评价内容最多 500 字")
    private String content;

    /** 评价图片（选填，压缩后的 dataURL 列表），整单共享写入每条菜品评价记录 */
    @Size(max = 6, message = "最多上传 6 张图片")
    private List<String> images;

    /** 菜品逐项评分（至少一项） */
    @Valid
    @NotEmpty(message = "请至少对一个菜品评分")
    private List<ItemRating> items;

    @Data
    public static class ItemRating {

        @NotNull(message = "菜品不能为空")
        private Long productId;

        @NotNull(message = "请为菜品打分")
        @Min(value = 1, message = "评分需在 1-5 之间")
        @Max(value = 5, message = "评分需在 1-5 之间")
        private Integer rating;
    }
}