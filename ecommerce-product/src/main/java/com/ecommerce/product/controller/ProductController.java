package com.ecommerce.product.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ecommerce.common.enums.ResultCode;
import com.ecommerce.common.exception.BusinessException;
import com.ecommerce.common.result.Result;
import com.ecommerce.product.entity.Product;
import com.ecommerce.product.service.CacheService;
import com.ecommerce.product.service.ProductService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

/**
 * 商品服务控制器
 *
 * @author ecommerce
 */
@RestController
@RequestMapping("/api/product")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    /**
     * 健康检查
     */
    @GetMapping("/hello")
    public Result<String> hello() {
        return Result.success("你好，这是商品服务！");
    }

    private final CacheService cacheService;

    /**
     * 根据 ID 查询商品（带缓存 + 分布式锁防击穿）
     */
    @GetMapping("/{id}")
    public Result<Product> getById(@PathVariable Long id) {
        Product product = cacheService.getProductWithCache(id, () -> {
            // 这个 Lambda 只在缓存未命中时执行（查数据库）
            return productService.getById(id);
        });

        if (product == null) {
            throw new BusinessException(ResultCode.PRODUCT_NOT_EXIST);
        }
        return Result.success(product);
    }

    /**
     * 分页查询商品列表
     *
     * 参数说明：
     * @param page    页码（默认1）
     * @param size    每页条数（默认10）
     * @param keyword 搜索关键词（可选，模糊匹配商品名称和描述）
     *
     * 返回 MyBatis-Plus 的 Page 对象，包含：
     * - records：当前页数据列表
     * - total：总记录数
     * - pages：总页数
     * - current：当前页码
     */
    @GetMapping("/list")
    public Result<Page<Product>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String keyword) {

        // 构建查询条件
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();

        // 关键词搜索：模糊匹配商品名称或描述
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w
                    .like(Product::getName, keyword)
                    .or()
                    .like(Product::getDescription, keyword)
            );
        }

        // 只查上架商品（status=1），按创建时间倒序
        wrapper.eq(Product::getStatus, 1)
                .orderByDesc(Product::getCreateTime);

        // 执行分页查询
        Page<Product> result = productService.page(new Page<>(page, size), wrapper);
        return Result.success(result);
    }

    /**
     * 新增商品
     *
     * @param request 商品请求体
     * @return 创建成功的商品信息
     */
    @PostMapping
    public Result<Product> create(@Valid @RequestBody ProductRequest request) {
        Product product = new Product();
        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setPrice(request.getPrice());
        product.setStock(request.getStock());
        product.setCategory(request.getCategory());
        product.setStatus(1);  // 默认上架

        productService.save(product);
        return Result.success(product);
    }

    /**
     * 更新商品
     *
     * @param id      商品ID
     * @param request 商品请求体
     * @return 更新后的商品信息
     */
    @PutMapping("/{id}")
    public Result<Product> update(
            @PathVariable Long id,
            @Valid @RequestBody ProductRequest request) {

        Product product = productService.getById(id);
        if (product == null) {
            throw new BusinessException(ResultCode.PRODUCT_NOT_EXIST);
        }

        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setPrice(request.getPrice());
        product.setStock(request.getStock());
        product.setCategory(request.getCategory());

        productService.updateById(product);
        cacheService.evictProductCache(id);
        return Result.success(product);
    }

    /**
     * 下架商品（软删除）
     *
     * 软删除：不真正删除数据，只修改状态标记
     * 好处：
     * - 数据可恢复（改回 status=1）
     * - 历史订单中的商品信息不丢失
     * - 可做数据分析
     *
     * @param id 商品ID
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        Product product = productService.getById(id);
        if (product == null) {
            throw new BusinessException(ResultCode.PRODUCT_NOT_EXIST);
        }

        // 软删除：status 0=下架 1=上架
        product.setStatus(0);
        productService.updateById(product);
        cacheService.evictProductCache(id);
        return Result.success();
    }

    /**
     * 扣减库存（供 Feign 远程调用）
     * 此接口由订单服务通过 Feign 调用
     */
    @PostMapping("/{id}/deduct")
    public Result<Void> deductStock(
            @PathVariable Long id,
            @RequestParam Integer quantity) {
        productService.deductStock(id, quantity);
        return Result.success();
    }

    /**
     * 商品请求体（DTO）
     *
     * 校验注解说明：
     * @NotBlank：字符串不能为 null 且不能全空格
     * @NotNull：数值不能为 null
     * @Positive：数值必须大于0
     */
    @Data
    public static class ProductRequest {

        @NotBlank(message = "商品名称不能为空")
        private String name;

        private String description;

        @NotNull(message = "价格不能为空")
        @Positive(message = "价格必须大于0")
        private BigDecimal price;

        @NotNull(message = "库存不能为空")
        @Positive(message = "库存必须大于0")
        private Integer stock;

        private String category;
    }
}