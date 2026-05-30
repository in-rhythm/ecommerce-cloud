package com.ecommerce.product.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ecommerce.common.enums.ResultCode;
import com.ecommerce.common.exception.BusinessException;
import com.ecommerce.product.entity.Product;
import com.ecommerce.product.mapper.ProductMapper;
import com.ecommerce.product.service.ProductService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class ProductServiceImpl extends ServiceImpl<ProductMapper, Product> implements ProductService {

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deductStock(Long productId, Integer quantity) {
        Product product = this.getById(productId);
        if (product == null) {
            throw new BusinessException(ResultCode.PRODUCT_NOT_EXIST);
        }
        if (product.getStock() < quantity) {
            log.info("库存不足, 准备抛出 STOCK_INSUFFICIENT");  // 加这行
            // ★ 这里应该用 STOCK_INSUFFICIENT，不是 STOCK_DEDUCT_FAILED
            throw new BusinessException(ResultCode.STOCK_INSUFFICIENT);
        }

        boolean success = lambdaUpdate()
                .eq(Product::getId, productId)
                .ge(Product::getStock, quantity)
                .setSql("stock = stock - " + quantity)
                .update();

        if (!success) {
            // ★ 并发冲突时才用这个
            throw new BusinessException(ResultCode.STOCK_DEDUCT_FAILED);
        }
    }
}
