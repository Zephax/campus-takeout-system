package com.campus.takeout.order.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 商家回复评价请求。
 */
@Data
public class ReplyReviewRequest {

    @NotBlank(message = "请填写回复内容")
    @Size(max = 500, message = "回复内容最多 500 字")
    private String reply;
}