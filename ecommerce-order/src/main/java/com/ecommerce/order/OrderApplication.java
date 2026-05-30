package com.ecommerce.order;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;  // ★ 新注解

/**
 * 订单服务启动类
 *
 * @EnableFeignClients：开启Feign声明式调用功能
 *
 * 这个注解的作用：
 * 启动时扫描所有带有 @FeignClient 注解的接口
 * 为每个接口生成一个动态代理实现类
 * 并注册到Spring容器中
 *
 * 没有这个注解，@FeignClient 接口就不会被扫描到！
 */
@SpringBootApplication(scanBasePackages = "com.ecommerce")
@EnableDiscoveryClient
@EnableFeignClients  // ★ 开启Feign
public class OrderApplication {
    public static void main(String[] args) {
        SpringApplication.run(OrderApplication.class, args);
    }
}