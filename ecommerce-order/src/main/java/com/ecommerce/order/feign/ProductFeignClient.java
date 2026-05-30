package com.ecommerce.order.feign;

import com.ecommerce.common.result.Result;
import com.ecommerce.order.feign.fallback.ProductFeignClientFallbackFactory;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 商品服务 Feign 客户端
 *
 * @author ecommerce
 */
@FeignClient(
        name = "ecommerce-product",
        path = "/api/product",
        fallbackFactory = ProductFeignClientFallbackFactory.class
)
public interface ProductFeignClient {

    @GetMapping("/{id}")
    Result<Map<String, Object>> getById(@PathVariable("id") Long id);

    @PostMapping("/{id}/deduct")
    Result<Void> deductStock(
            @PathVariable("id") Long id,
            @RequestParam("quantity") Integer quantity
    );
}