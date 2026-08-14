package com.rice.trade.controller;

import com.rice.trade.dto.BatchDeleteRequest;
import com.rice.trade.dto.CustomerCompanyRequest;
import com.rice.trade.dto.CustomerCompanyResponse;
import com.rice.trade.service.CustomerCompanyService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/customer-companies")
public class CustomerCompanyController {

    private final CustomerCompanyService customerCompanyService;

    public CustomerCompanyController(CustomerCompanyService customerCompanyService) {
        this.customerCompanyService = customerCompanyService;
    }

    @GetMapping
    public List<CustomerCompanyResponse> list() { return customerCompanyService.list(); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CustomerCompanyResponse create(@Valid @RequestBody CustomerCompanyRequest request) {
        return customerCompanyService.create(request);
    }

    @PutMapping("/{id}")
    public CustomerCompanyResponse update(@PathVariable Long id, @Valid @RequestBody CustomerCompanyRequest request) {
        return customerCompanyService.update(id, request);
    }

    @PostMapping("/batch-delete")
    public void deleteBatch(@Valid @RequestBody BatchDeleteRequest request) {
        customerCompanyService.deleteBatch(request.ids());
    }
}
