package com.ecommerce.order.feign.fallback;

import com.ecommerce.common.enums.ResultCode;
import com.ecommerce.common.result.Result;
import com.ecommerce.order.feign.UserFeignClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@Component
public class UserFeignClientFallbackFactory implements FallbackFactory<UserFeignClient> {

    @Override
    public UserFeignClient create(Throwable cause) {
        log.error("用户服务调用失败，触发降级", cause);

        return new UserFeignClient() {
            @Override
            public Result<Map<String, Object>> getById(Long id) {
                log.info("执行降级逻辑: getById({})", id);
                Map<String, Object> fallbackData = new HashMap<>();
                fallbackData.put("id", id);
                fallbackData.put("username", "用户服务暂不可用");
                fallbackData.put("fallback", true);
                return Result.failure(ResultCode.SERVICE_UNAVAILABLE, "用户服务暂不可用");
            }
        };
    }
}