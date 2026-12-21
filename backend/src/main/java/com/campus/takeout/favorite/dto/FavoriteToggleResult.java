package com.campus.takeout.favorite.dto;

import lombok.Data;

/**
 * 收藏切换结果：切换后的收藏状态。
 */
@Data
public class FavoriteToggleResult {

    private boolean favorited;

    public FavoriteToggleResult(boolean favorited) {
        this.favorited = favorited;
    }
}