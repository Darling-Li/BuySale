package com.rice.trade.service;

import com.rice.trade.dto.CustomerCompanyRequest;
import com.rice.trade.dto.CustomerCompanyResponse;
import com.rice.trade.entity.CustomerCompany;
import com.rice.trade.exception.BusinessException;
import com.rice.trade.exception.ResourceNotFoundException;
import com.rice.trade.mapper.CustomerCompanyMapper;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerCompanyService {

    private final CustomerCompanyMapper customerCompanyMapper;

    public CustomerCompanyService(CustomerCompanyMapper customerCompanyMapper) {
        this.customerCompanyMapper = customerCompanyMapper;
    }

    @Transactional(readOnly = true)
    public List<CustomerCompanyResponse> list() {
        return customerCompanyMapper.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional
    public CustomerCompanyResponse create(CustomerCompanyRequest request) {
        CustomerCompany company = new CustomerCompany();
        apply(company, request);
        assertNameAvailable(company.getCompanyName(), null);
        assertPhoneAvailable(company.getContactPhone(), null);
        customerCompanyMapper.insert(company);
        return toResponse(require(company.getId()));
    }

    @Transactional
    public CustomerCompanyResponse update(Long id, CustomerCompanyRequest request) {
        CustomerCompany company = require(id);
        apply(company, request);
        assertNameAvailable(company.getCompanyName(), id);
        assertPhoneAvailable(company.getContactPhone(), id);
        customerCompanyMapper.update(company);
        return toResponse(require(id));
    }

    @Transactional
    public void deleteBatch(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new BusinessException("请选择要删除的客户");
        }
        List<Long> distinctIds = ids.stream().distinct().toList();
        for (Long id : distinctIds) require(id);
        customerCompanyMapper.deleteByIds(distinctIds);
    }

    private CustomerCompany require(Long id) {
        CustomerCompany company = customerCompanyMapper.findById(id);
        if (company == null) throw new ResourceNotFoundException("客户不存在：" + id);
        return company;
    }

    private void apply(CustomerCompany company, CustomerCompanyRequest request) {
        company.setCustomerType(normalizeType(request.customerType()));
        company.setCompanyName(trim(request.companyName()));
        company.setContactName(trim(request.contactName()));
        company.setContactPhone(trim(request.contactPhone()));
        company.setAddress(trim(request.address()));
    }

    private void assertNameAvailable(String name, Long currentId) {
        CustomerCompany existing = customerCompanyMapper.findByCompanyName(name);
        if (existing != null && !existing.getId().equals(currentId)) {
            throw new BusinessException("客户名称已存在：" + name);
        }
    }

    private void assertPhoneAvailable(String phone, Long currentId) {
        if (phone == null || phone.isBlank()) return;
        CustomerCompany existing = customerCompanyMapper.findByContactPhone(phone);
        if (existing != null && !existing.getId().equals(currentId)) {
            throw new BusinessException("手机号已被其他客户使用：" + phone);
        }
    }

    private CustomerCompanyResponse toResponse(CustomerCompany company) {
        return new CustomerCompanyResponse(
                company.getId(), company.getCustomerType(), company.getCompanyName(), company.getContactName(),
                company.getContactPhone(), company.getAddress(), company.getCreatedAt(), company.getUpdatedAt()
        );
    }

    private String normalizeType(String value) { return "PERSONAL".equalsIgnoreCase(value) ? "PERSONAL" : "COMPANY"; }
    private String trim(String value) { return value == null ? null : value.trim(); }
}
