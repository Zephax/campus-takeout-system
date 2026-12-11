package com.campus.takeout.cart.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.takeout.cart.entity.CartItem;
import org.apache.ibatis.annotations.Mapper;

/**
 * 购物车商品明细 Mapper。
 */
@Mapper
public interface CartItemMapper extends BaseMapper<CartItem> {
}
