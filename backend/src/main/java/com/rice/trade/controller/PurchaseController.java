package com.rice.trade.controller;

import com.rice.trade.dto.CreatePurchaseRequest;
import com.rice.trade.dto.PurchaseResponse;
import com.rice.trade.dto.PurchaseCustomerProfileResponse;
import com.rice.trade.dto.PageResponse;
import com.rice.trade.service.PurchaseService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/purchases")
public class PurchaseController {

    private final PurchaseService purchaseService;

    public PurchaseController(PurchaseService purchaseService) {
        this.purchaseService = purchaseService;
    }

    @GetMapping
    public PageResponse<PurchaseResponse> search(
            @RequestParam(required = false) String productType,
            @RequestParam(required = false) Long warehouseId,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return purchaseService.search(productType, warehouseId, keyword, page, size);
    }

    @GetMapping("/{id}")
    public PurchaseResponse findById(@PathVariable Long id) {
        return purchaseService.findById(id);
    }

    @GetMapping("/customer-profile")
    public PurchaseCustomerProfileResponse customerProfile(
            @RequestParam(required = false) String phone,
            @RequestParam(required = false) String name
    ) {
        return purchaseService.findCustomerProfile(phone, name);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PurchaseResponse create(@Valid @RequestBody CreatePurchaseRequest request) {
        return purchaseService.create(request);
    }

    @PutMapping("/{id}")
    public PurchaseResponse update(
            @PathVariable Long id,
            @Valid @RequestBody CreatePurchaseRequest request
    ) {
        return purchaseService.update(id, request);
    }
}
