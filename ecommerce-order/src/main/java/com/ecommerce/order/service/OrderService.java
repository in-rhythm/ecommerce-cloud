package com.ecommerce.order.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ecommerce.order.entity.Order;

public interface OrderService extends IService<Order> {

    /**
     * 创建订单（涉及跨服务调用 + 分布式事务）
     */
    Order createOrder(Order order);
}