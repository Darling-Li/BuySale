package com.rice.trade.service;

import com.rice.trade.dto.ProductCategoryRequest;
import com.rice.trade.dto.ProductCategoryResponse;
import com.rice.trade.dto.ProductTypeOption;
import com.rice.trade.entity.ProductCategory;
import com.rice.trade.exception.BusinessException;
import com.rice.trade.exception.ResourceNotFoundException;
import com.rice.trade.mapper.ProductCategoryMapper;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class ProductCategoryService {

    private final ProductCategoryMapper productCategoryMapper;
    private final BaseDataCacheService baseDataCacheService;

    public ProductCategoryService(ProductCategoryMapper productCategoryMapper, BaseDataCacheService baseDataCacheService) {
        this.productCategoryMapper = productCategoryMapper;
        this.baseDataCacheService = baseDataCacheService;
    }

    @Transactional(readOnly = true)
    public List<ProductCategoryResponse> listAll() {
        return cachedCategories().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ProductTypeOption> enabledOptions() {
        return cachedCategories().stream()
                .filter(ProductCategory::isEnabled)
                .map(category -> new ProductTypeOption(category.getCode(), category.getName()))
                .toList();
    }

    @Transactional
    public ProductCategoryResponse create(ProductCategoryRequest request) {
        ProductCategory category = new ProductCategory();
        apply(category, request);
        category.setSystemBuiltin(false);
        assertCodeAvailable(category.getCode(), null);
        evictCacheAfterTransaction();
        productCategoryMapper.insert(category);
        ProductCategory saved = productCategoryMapper.findById(category.getId());
        return toResponse(saved);
    }

    @Transactional
    public ProductCategoryResponse update(Long id, ProductCategoryRequest request) {
        ProductCategory category = productCategoryMapper.findById(id);
        if (category == null) {
            throw new ResourceNotFoundException("商品种类不存在：" + id);
        }
        if (category.isSystemBuiltin()) {
            throw new BusinessException("系统默认种类不能修改");
        }
        if (!category.getCode().equals(normalizeCode(request.code()))) {
            throw new BusinessException("商品种类编码创建后不能修改");
        }
        apply(category, request);
        assertCodeAvailable(category.getCode(), id);
        evictCacheAfterTransaction();
        productCategoryMapper.update(category);
        ProductCategory saved = productCategoryMapper.findById(id);
        return toResponse(saved);
    }

    @Transactional
    public void deleteBatch(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new BusinessException("请选择要删除的商品种类");
        }
        List<Long> distinctIds = ids.stream().distinct().toList();
        for (Long id : distinctIds) {
            ProductCategory category = productCategoryMapper.findById(id);
            if (category == null) {
                throw new ResourceNotFoundException("商品种类不存在：" + id);
            }
            if (category.isSystemBuiltin()) {
                throw new BusinessException("系统默认种类不能删除：" + category.getName());
            }
        }
        evictCacheAfterTransaction();
        productCategoryMapper.deleteByIds(distinctIds);
    }

    @Transactional(readOnly = true)
    public String labelOf(String code) {
        if (code == null || code.isBlank()) {
            return "";
        }
        ProductCategory category = findCachedByCode(normalizeCode(code));
        return category == null ? code : category.getName();
    }

    @Transactional(readOnly = true)
    public String requireEnabledCode(String code) {
        String normalizedCode = normalizeCode(code);
        if (normalizedCode.isBlank()) {
            throw new BusinessException("商品类型不能为空");
        }
        ProductCategory category = findCachedByCode(normalizedCode);
        if (category == null || !category.isEnabled()) {
            throw new BusinessException("商品种类不存在或已禁用：" + normalizedCode);
        }
        return normalizedCode;
    }

    private void apply(ProductCategory category, ProductCategoryRequest request) {
        category.setCode(normalizeCode(request.code()));
        category.setName(request.name().trim());
        category.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
        category.setEnabled(request.enabled() == null || request.enabled());
        category.setRemark(trim(request.remark()));
    }

    private void assertCodeAvailable(String code, Long currentId) {
        ProductCategory existing = productCategoryMapper.findByCode(code);
        if (existing != null && !existing.getId().equals(currentId)) {
            throw new BusinessException("商品种类编码已存在：" + code);
        }
    }

    private List<ProductCategory> cachedCategories() {
        return baseDataCacheService.productCategories(productCategoryMapper::listAll);
    }

    private ProductCategory findCachedByCode(String code) {
        return cachedCategories().stream()
                .filter(category -> category.getCode().equals(code))
                .findFirst()
                .orElse(null);
    }

    private void evictCacheAfterTransaction() {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            baseDataCacheService.evictProductCategories();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                baseDataCacheService.evictProductCategories();
            }
        });
    }

    private ProductCategoryResponse toResponse(ProductCategory category) {
        return new ProductCategoryResponse(
                category.getId(),
                category.getCode(),
                category.getName(),
                category.isSystemBuiltin(),
                category.getSortOrder(),
                category.isEnabled(),
                category.getRemark(),
                category.getCreatedAt(),
                category.getUpdatedAt()
        );
    }

    private String normalizeCode(String code) {
        return code == null ? "" : code.trim().toUpperCase();
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }
}
