package com.campus.takeout.merchant.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 店铺类型下拉选项。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ShopTypeOption {

    private String code;

    private String name;

    private String description;
}