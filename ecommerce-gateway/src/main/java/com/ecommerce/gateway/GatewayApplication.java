package com.ecommerce.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * 网关服务启动类
 *
 * 注意：
 * 1. 这里没有 @EnableFeignClients，因为网关不需要远程调用其他服务
 *    网关是通过"路由转发"的，不是通过Feign
 * 2. 有 @EnableDiscoveryClient，网关也需要注册到Nacos
 *    （虽然网关是被客户端访问的入口，但注册后可以在监控中看到它）
 * 3. 没有 @RestController，网关不写业务接口，只做路由转发
 */
@SpringBootApplication(scanBasePackages = "com.ecommerce")
@EnableDiscoveryClient
public class GatewayApplication {
    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }
}