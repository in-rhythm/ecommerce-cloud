package com.ecommerce.order.feign.fallback;

import com.ecommerce.common.enums.ResultCode;
import com.ecommerce.common.result.Result;
import com.ecommerce.order.feign.ProductFeignClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@Component
public class ProductFeignClientFallbackFactory implements FallbackFactory<ProductFeignClient> {

    @Override
    public ProductFeignClient create(Throwable cause) {
        log.error("商品服务调用失败，触发降级", cause);

        return new ProductFeignClient() {
            @Override
            public Result<Map<String, Object>> getById(Long id) {
                log.info("执行降级逻辑: getById({})", id);
                Map<String, Object> fallbackData = new HashMap<>();
                fallbackData.put("id", id);
                fallbackData.put("name", "商品服务暂不可用");
                fallbackData.put("fallback", true);
                return Result.failure(ResultCode.SERVICE_UNAVAILABLE, "商品服务暂不可用");
            }

            @Override
            public Result<Void> deductStock(Long id, Integer quantity) {
                log.info("执行降级逻辑: deductStock({}, {})", id, quantity);
                return Result.failure(ResultCode.SERVICE_UNAVAILABLE, "商品服务暂不可用，库存扣减失败");
            }
        };
    }
}