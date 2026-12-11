package com.campus.takeout.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.takeout.order.entity.Orders;
import org.apache.ibatis.annotations.Mapper;

/**
 * 订单主表 Mapper。
 */
@Mapper
public interface OrdersMapper extends BaseMapper<Orders> {
}
