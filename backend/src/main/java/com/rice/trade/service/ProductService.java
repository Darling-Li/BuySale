package com.rice.trade.service;

import com.rice.trade.dto.ProductRequest;
import com.rice.trade.dto.ProductResponse;
import com.rice.trade.entity.Product;
import com.rice.trade.exception.BusinessException;
import com.rice.trade.exception.ResourceNotFoundException;
import com.rice.trade.mapper.ProductMapper;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {
    private final ProductMapper productMapper;
    private final ProductCategoryService productCategoryService;

    public ProductService(ProductMapper productMapper, ProductCategoryService productCategoryService) {
        this.productMapper = productMapper;
        this.productCategoryService = productCategoryService;
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> list(String productType, boolean enabledOnly) {
        String type = productType == null || productType.isBlank() ? null : productCategoryService.requireEnabledCode(productType);
        return productMapper.search(type, enabledOnly).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public Product requireEnabledProduct(String productType, String name) {
        String type = productCategoryService.requireEnabledCode(productType);
        String normalizedName = name == null ? "" : name.trim();
        Product product = productMapper.findByTypeAndName(type, normalizedName);
        if (product == null || !product.isEnabled()) throw new BusinessException("货品不存在或已禁用：" + normalizedName);
        return product;
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        Product product = new Product();
        apply(product, request);
        assertNameAvailable(product.getProductType(), product.getName(), null);
        productMapper.insert(product);
        return toResponse(require(product.getId()));
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product product = require(id);
        apply(product, request);
        assertNameAvailable(product.getProductType(), product.getName(), id);
        productMapper.update(product);
        return toResponse(require(id));
    }

    @Transactional
    public void deleteBatch(List<Long> ids) {
        if (ids == null || ids.isEmpty()) throw new BusinessException("请选择要删除的货品");
        List<Long> distinctIds = ids.stream().distinct().toList();
        for (Long id : distinctIds) require(id);
        productMapper.deleteByIds(distinctIds);
    }

    private void apply(Product product, ProductRequest request) {
        product.setProductType(productCategoryService.requireEnabledCode(request.productType()));
        product.setName(request.name().trim());
        product.setEnabled(request.enabled() == null || request.enabled());
    }

    private Product require(Long id) {
        Product product = productMapper.findById(id);
        if (product == null) throw new ResourceNotFoundException("货品不存在：" + id);
        return product;
    }

    private void assertNameAvailable(String type, String name, Long currentId) {
        Product existing = productMapper.findByTypeAndName(type, name);
        if (existing != null && !existing.getId().equals(currentId)) throw new BusinessException("该大类下货品名称已存在：" + name);
    }

    private ProductResponse toResponse(Product product) {
        return new ProductResponse(product.getId(), product.getProductType(), productCategoryService.labelOf(product.getProductType()), product.getName(), product.isEnabled(), product.getCreatedAt(), product.getUpdatedAt());
    }
}
