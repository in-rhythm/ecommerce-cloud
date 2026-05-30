package com.ecommerce.order.feign;

import com.ecommerce.common.result.Result;
import com.ecommerce.order.feign.fallback.UserFeignClientFallbackFactory;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.Map;

/**
 * 用户服务 Feign 客户端
 *
 * @author ecommerce
 */
@FeignClient(
        name = "ecommerce-user",
        path = "/api/user",
        fallbackFactory = UserFeignClientFallbackFactory.class
)
public interface UserFeignClient {

    @GetMapping("/{id}")
    Result<Map<String, Object>> getById(@PathVariable("id") Long id);
}