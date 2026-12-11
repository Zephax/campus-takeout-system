package com.campus.takeout.payment.service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.takeout.common.BusinessException;
import com.campus.takeout.common.ResultCode;
import com.campus.takeout.order.entity.Orders;
import com.campus.takeout.order.enums.OrderStatus;
import com.campus.takeout.order.mapper.OrdersMapper;
import com.campus.takeout.payment.entity.Payment;
import com.campus.takeout.payment.mapper.PaymentMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 模拟支付：不接第三方渠道，直接落一条 SUCCESS 支付记录并把订单推进到待接单。
 */
@Service
public class PaymentService {

    private static final DateTimeFormatter NO_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");
    private static final SecureRandom RANDOM = new SecureRandom();

    private final PaymentMapper paymentMapper;
    private final OrdersMapper ordersMapper;

    public PaymentService(PaymentMapper paymentMapper, OrdersMapper ordersMapper) {
        this.paymentMapper = paymentMapper;
        this.ordersMapper = ordersMapper;
    }

    /**
     * 支付订单。订单状态迁移用带条件的 UPDATE 完成：
     * 只有仍处于"待支付 + 未支付"的订单才会被更新，并发/重复点击时第二个请求影响 0 行，直接失败。
     * <p>
     * 调用方（OrderService.pay）已开启事务，这里加入同一事务：状态更新与流水写入同生共死。
     */
    @Transactional(rollbackFor = Exception.class)
    public void mockPay(Orders order) {
        LocalDateTime now = LocalDateTime.now();
        LambdaUpdateWrapper<Orders> wrapper = Wrappers.<Orders>lambdaUpdate()
                .eq(Orders::getId, order.getId())
                .eq(Orders::getUserId, order.getUserId())
                .eq(Orders::getOrderStatus, OrderStatus.PENDING_PAYMENT)
                .eq(Orders::getPayStatus, Orders.PAY_STATUS_UNPAID)
                .set(Orders::getOrderStatus, OrderStatus.PENDING_ACCEPT)
                .set(Orders::getPayStatus, Orders.PAY_STATUS_PAID)
                .set(Orders::getPayTime, now);

        int rows = ordersMapper.update(null, wrapper);
        if (rows != 1) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "订单已支付或状态已变更，请刷新后重试");
        }

        Payment payment = new Payment();
        payment.setOrderId(order.getId());
        payment.setPaymentNo(generatePaymentNo());
        payment.setAmount(order.getPayAmount());
        payment.setPaymentMethod(Payment.METHOD_MOCK);
        payment.setPaymentStatus(Payment.STATUS_SUCCESS);
        payment.setPayTime(now);
        paymentMapper.insert(payment);
    }

    private String generatePaymentNo() {
        return "PAY" + LocalDateTime.now().format(NO_TIME_FORMAT)
                + String.format("%05d", RANDOM.nextInt(100_000));
    }
}
