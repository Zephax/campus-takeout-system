package com.campus.takeout.payment.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.takeout.payment.entity.Payment;
import org.apache.ibatis.annotations.Mapper;

/**
 * 模拟支付记录 Mapper。
 */
@Mapper
public interface PaymentMapper extends BaseMapper<Payment> {
}
