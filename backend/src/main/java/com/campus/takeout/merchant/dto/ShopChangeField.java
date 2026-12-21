package com.campus.takeout.merchant.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 店铺资料变更项：field 供前端判断是否为 logo 等特殊渲染。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ShopChangeField {

    private String field;

    private String label;

    private String oldText;

    private String newText;
}
