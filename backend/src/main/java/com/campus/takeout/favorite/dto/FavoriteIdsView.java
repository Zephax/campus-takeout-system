package com.campus.takeout.favorite.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 当前用户已收藏的店铺/菜品 id 集合，供首页、店铺详情批量标记收藏状态。
 */
@Data
public class FavoriteIdsView {

    private List<Long> shopIds = new ArrayList<>();

    private List<Long> productIds = new ArrayList<>();
}