package com.ecommerce.order.service.impl;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ecommerce.common.enums.ResultCode;
import com.ecommerce.common.exception.BusinessException;
import com.ecommerce.common.result.Result;
import com.ecommerce.order.entity.Order;
import com.ecommerce.order.feign.ProductFeignClient;
import com.ecommerce.order.feign.UserFeignClient;
import com.ecommerce.order.mapper.OrderMapper;
import com.ecommerce.order.mq.OrderMessageProducer;
import com.ecommerce.order.service.OrderService;

// ★★★ 导入Seata的全局事务注解 ★★★
import io.seata.spring.annotation.GlobalTransactional;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl extends ServiceImpl<OrderMapper, Order> implements OrderService {

    private final UserFeignClient userFeignClient;
    private final ProductFeignClient productFeignClient;
    private final OrderMessageProducer orderMessageProducer;

    @Override
    @GlobalTransactional(name = "create-order", rollbackFor = Exception.class)
    public Order createOrder(Order order) {
        log.info("开始创建订单: userId={}, productId={}, quantity={}",
                order.getUserId(), order.getProductId(), order.getQuantity());

        // 1. 远程校验用户
        Result<Map<String, Object>> userResult = userFeignClient.getById(order.getUserId());
        if (!userResult.isSuccess() || userResult.getData() == null) {
            throw new BusinessException(ResultCode.USER_NOT_EXIST);
        }
        log.info("用户校验通过: {}", userResult.getData().get("username"));

        // 2. 远程扣减库存
        Result<Void> stockResult = productFeignClient.deductStock(
                order.getProductId(), order.getQuantity());

        log.info("库存扣减结果: code={}, message={}, success={}",
                stockResult.getCode(), stockResult.getMessage(), stockResult.isSuccess());

        if (!stockResult.isSuccess()) {
            throw new BusinessException(stockResult.getCode(), stockResult.getMessage());
        }
        log.info("库存扣减成功");

        // 3. 保存订单
        order.setOrderNo(IdUtil.getSnowflakeNextIdStr());
        order.setStatus("CREATED");
        order.setTotalAmount(BigDecimal.ZERO);
        this.save(order);

        log.info("订单创建成功: orderNo={}", order.getOrderNo());

        // 4. 发送异步通知（不参与 Seata 事务，失败不影响主流程）
        try {
            String orderInfo = String.format(
                    "{\"orderNo\":\"%s\",\"userId\":%d,\"productId\":%d,\"quantity\":%d}",
                    order.getOrderNo(), order.getUserId(), order.getProductId(), order.getQuantity()
            );
            orderMessageProducer.sendOrderNotification(orderInfo);
        } catch (Exception e) {
            log.error("消息发送失败（不影响主流程）: {}", e.getMessage());
            // 失败只记日志，不抛异常，不影响订单创建结果
            // 生产环境可以写入数据库，用定时任务补偿
        }

        return order;
    }
}