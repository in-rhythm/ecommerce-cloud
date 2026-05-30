package com.ecommerce.order.controller;

import com.ecommerce.common.result.Result;
import com.ecommerce.order.entity.Order;
import com.ecommerce.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 订单服务控制器
 *
 * @author ecommerce
 */
@RestController
@RequestMapping("/api/order")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @GetMapping("/hello")
    public Result<String> hello() {
        return Result.success("你好，这是订单服务！");
    }

    @PostMapping("/create")
    public Result<Order> create(@RequestBody Order order) {
        Order createdOrder = orderService.createOrder(order);
        return Result.success(createdOrder);
    }
}