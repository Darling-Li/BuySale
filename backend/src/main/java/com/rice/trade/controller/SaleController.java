package com.rice.trade.controller;

import com.rice.trade.dto.CreateSaleRequest;
import com.rice.trade.dto.CreateSaleSettlementRequest;
import com.rice.trade.dto.SaleResponse;
import com.rice.trade.dto.SaleCustomerProfileResponse;
import com.rice.trade.dto.PageResponse;
import com.rice.trade.service.SaleService;
import jakarta.validation.Valid;
import java.util.List;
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
@RequestMapping("/api/sales")
public class SaleController {

    private final SaleService saleService;

    public SaleController(SaleService saleService) {
        this.saleService = saleService;
    }

    @GetMapping
    public PageResponse<SaleResponse> search(
            @RequestParam(required = false) String productType,
            @RequestParam(required = false) Long warehouseId,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return saleService.search(productType, warehouseId, keyword, page, size);
    }

    @GetMapping("/{id}")
    public SaleResponse findById(@PathVariable Long id) {
        return saleService.findById(id);
    }

    @GetMapping("/unsettled")
    public List<SaleResponse> searchUnsettled(@RequestParam(required = false) String phone) {
        return saleService.searchUnsettled(phone);
    }

    @GetMapping("/customer-profile")
    public SaleCustomerProfileResponse customerProfile(
            @RequestParam(required = false) String phone,
            @RequestParam(required = false) String name
    ) {
        return saleService.findPersonalCustomerProfile(phone, name);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SaleResponse create(@Valid @RequestBody CreateSaleRequest request) {
        return saleService.create(request);
    }

    @PutMapping("/{id}")
    public SaleResponse update(
            @PathVariable Long id,
            @Valid @RequestBody CreateSaleRequest request
    ) {
        return saleService.update(id, request);
    }

    @PostMapping("/{id}/settlements")
    @ResponseStatus(HttpStatus.CREATED)
    public SaleResponse createSettlement(
            @PathVariable Long id,
            @Valid @RequestBody CreateSaleSettlementRequest request
    ) {
        return saleService.createSettlement(id, request);
    }

}
