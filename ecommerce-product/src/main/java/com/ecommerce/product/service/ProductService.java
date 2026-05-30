package com.ecommerce.product.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ecommerce.product.entity.Product;

public interface ProductService extends IService<Product> {

    /**
     * 扣减库存
     * @param productId 商品ID
     * @param quantity 扣减数量
     */
    void deductStock(Long productId, Integer quantity);
}