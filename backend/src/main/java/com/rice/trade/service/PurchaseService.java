package com.rice.trade.service;

import com.rice.trade.dto.CreatePurchaseItemRequest;
import com.rice.trade.dto.CreatePurchaseRequest;
import com.rice.trade.dto.PageResponse;
import com.rice.trade.dto.PurchaseCustomerProfileResponse;
import com.rice.trade.dto.PurchaseItemResponse;
import com.rice.trade.dto.PurchaseResponse;
import com.rice.trade.entity.InventoryTransaction;
import com.rice.trade.entity.ProductUnit;
import com.rice.trade.entity.PurchaseOrder;
import com.rice.trade.entity.PurchaseOrderItem;
import com.rice.trade.entity.SaleOrder;
import com.rice.trade.entity.SaleSettlement;
import com.rice.trade.entity.Warehouse;
import com.rice.trade.enums.BusinessType;
import com.rice.trade.enums.TransactionType;
import com.rice.trade.exception.BusinessException;
import com.rice.trade.exception.ResourceNotFoundException;
import com.rice.trade.mapper.InventoryTransactionMapper;
import com.rice.trade.mapper.PurchaseOrderItemMapper;
import com.rice.trade.mapper.PurchaseOrderMapper;
import com.rice.trade.mapper.SaleOrderMapper;
import com.rice.trade.mapper.SaleSettlementMapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PurchaseService {

    private final PurchaseOrderMapper purchaseOrderMapper;
    private final PurchaseOrderItemMapper purchaseOrderItemMapper;
    private final InventoryTransactionMapper inventoryTransactionMapper;
    private final OrderNumberService orderNumberService;
    private final WarehouseService warehouseService;
    private final InventoryService inventoryService;
    private final ProductCategoryService productCategoryService;
    private final ProductService productService;
    private final ProductUnitService productUnitService;
    private final SaleOrderMapper saleOrderMapper;
    private final SaleSettlementMapper saleSettlementMapper;

    public PurchaseService(
            PurchaseOrderMapper purchaseOrderMapper,
            PurchaseOrderItemMapper purchaseOrderItemMapper,
            InventoryTransactionMapper inventoryTransactionMapper,
            OrderNumberService orderNumberService,
            WarehouseService warehouseService,
            InventoryService inventoryService,
            ProductCategoryService productCategoryService,
            ProductService productService,
            ProductUnitService productUnitService,
            SaleOrderMapper saleOrderMapper,
            SaleSettlementMapper saleSettlementMapper
    ) {
        this.purchaseOrderMapper = purchaseOrderMapper;
        this.purchaseOrderItemMapper = purchaseOrderItemMapper;
        this.inventoryTransactionMapper = inventoryTransactionMapper;
        this.orderNumberService = orderNumberService;
        this.warehouseService = warehouseService;
        this.inventoryService = inventoryService;
        this.productCategoryService = productCategoryService;
        this.productService = productService;
        this.productUnitService = productUnitService;
        this.saleOrderMapper = saleOrderMapper;
        this.saleSettlementMapper = saleSettlementMapper;
    }

    @Transactional(readOnly = true)
    public PageResponse<PurchaseResponse> search(
            String productType,
            Long warehouseId,
            String keyword,
            int page,
            int size
    ) {
        int normalizedPage = Math.max(1, page);
        int normalizedSize = Math.min(100, Math.max(1, size));
        String normalizedKeyword = cleanKeyword(keyword);
        long total = purchaseOrderMapper.countSearch(productType, warehouseId, normalizedKeyword);
        List<PurchaseResponse> items = total == 0 ? List.of() : purchaseOrderMapper.searchPage(
                productType,
                warehouseId,
                normalizedKeyword,
                (long) (normalizedPage - 1) * normalizedSize,
                normalizedSize
        ).stream().map(this::toResponse).toList();
        return PageResponse.of(items, normalizedPage, normalizedSize, total);
    }

    @Transactional(readOnly = true)
    public PurchaseResponse findById(Long id) {
        PurchaseOrder order = purchaseOrderMapper.findById(id);
        if (order == null) throw new ResourceNotFoundException("采购记录不存在：" + id);
        return toResponse(order);
    }

    @Transactional(readOnly = true)
    public PurchaseCustomerProfileResponse findCustomerProfile(String phone, String name) {
        String normalizedPhone = trim(phone);
        String normalizedName = trim(name);
        if ((normalizedPhone == null || normalizedPhone.isBlank()) && (normalizedName == null || normalizedName.isBlank())) return null;
        PurchaseOrder purchase = normalizedPhone != null && !normalizedPhone.isBlank()
                ? purchaseOrderMapper.findByCounterpartyPhone(normalizedPhone).stream().findFirst().orElse(null)
                : purchaseOrderMapper.findByCounterpartyName(normalizedName).stream().findFirst().orElse(null);
        SaleOrder sale = normalizedPhone != null && !normalizedPhone.isBlank()
                ? saleOrderMapper.findByBuyerPhone(normalizedPhone).stream().findFirst().orElse(null)
                : saleOrderMapper.findByBuyerName(normalizedName).stream().findFirst().orElse(null);
        if (sale == null && purchase == null) return null;
        if (purchase == null || (sale != null && !sale.getSoldAt().isBefore(purchase.getPurchasedAt()))) {
            return new PurchaseCustomerProfileResponse(sale.getBuyerName(), sale.getBuyerPhone(), sale.getBuyerProvince(), sale.getBuyerCity(), sale.getBuyerCounty(), sale.getBuyerAddressDetail());
        }
        return new PurchaseCustomerProfileResponse(purchase.getCounterpartyName(), purchase.getCounterpartyPhone(), purchase.getCounterpartyProvince(), purchase.getCounterpartyCity(), purchase.getCounterpartyCounty(), purchase.getCounterpartyAddressDetail());
    }

    @Transactional
    public PurchaseResponse create(CreatePurchaseRequest request) {
        Warehouse warehouse = warehouseService.requireWarehouse(request.warehouseId());
        List<PurchaseItemBuild> builds = request.items().stream().map(this::toItem).toList();
        List<PurchaseOrderItem> items = builds.stream().map(PurchaseItemBuild::item).toList();
        BigDecimal totalAmount = items.stream().map(PurchaseOrderItem::getTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
        BigDecimal originalTotalAmount = builds.stream().map(PurchaseItemBuild::originalAmount).reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
        LinkedHashSet<InventoryScope> inventoryScopes = new LinkedHashSet<>();
        items.forEach(item -> inventoryScopes.add(
                new InventoryScope(warehouse.getId(), item.getProductType(), item.getProductName())
        ));
        lockInventoryScopes(inventoryScopes);

        PurchaseOrder order = new PurchaseOrder();
        order.setWarehouse(warehouse);
        order.setCounterpartyName(normalizeName(request.counterpartyName()));
        order.setCounterpartyPhone(trim(request.counterpartyPhone()));
        order.setCounterpartyProvince(trim(request.counterpartyProvince()));
        order.setCounterpartyCity(trim(request.counterpartyCity()));
        order.setCounterpartyCounty(trim(request.counterpartyCounty()));
        order.setCounterpartyAddressDetail(trim(request.counterpartyAddressDetail()));
        order.setTotalAmount(totalAmount);
        order.setPurchasedAt(request.purchasedAt());
        order.setRemark(appendOriginalAmountRemark(request.remark(), originalTotalAmount, totalAmount));
        order.setOrderNo(orderNumberService.next(BusinessType.PURCHASE, order.getPurchasedAt()));
        purchaseOrderMapper.insert(order);

        for (PurchaseOrderItem item : items) {
            item.setPurchaseOrderId(order.getId());
            purchaseOrderItemMapper.insert(item);
            inventoryService.increase(warehouse, item.getProductType(), item.getProductName(), item.getWeightJin(), item.getPricePerJin());
            inventoryTransactionMapper.insert(transaction(order, item));
        }

        PurchaseOrder saved = purchaseOrderMapper.findById(order.getId());
        settleSelectedSales(saved, request);
        return toResponse(purchaseOrderMapper.findById(saved.getId()));
    }

    @Transactional
    public PurchaseResponse update(Long id, CreatePurchaseRequest request) {
        PurchaseOrder existing = purchaseOrderMapper.findById(id);
        if (existing == null) throw new ResourceNotFoundException("采购记录不存在：" + id);

        Warehouse warehouse = warehouseService.requireWarehouse(request.warehouseId());
        List<PurchaseItemBuild> builds = request.items().stream().map(this::toItem).toList();
        List<PurchaseOrderItem> updatedItems = builds.stream().map(PurchaseItemBuild::item).toList();
        BigDecimal totalAmount = updatedItems.stream().map(PurchaseOrderItem::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
        BigDecimal existingOffset = offsetAmount(id);
        if (totalAmount.compareTo(existingOffset) < 0) {
            throw new BusinessException("采购金额不能低于已抵扣金额 " + existingOffset);
        }

        LinkedHashSet<InventoryScope> affectedScopes = new LinkedHashSet<>();
        for (PurchaseOrderItem item : items(existing)) {
            affectedScopes.add(new InventoryScope(existing.getWarehouse().getId(), item.getProductType(), item.getProductName()));
        }
        for (PurchaseOrderItem item : updatedItems) {
            affectedScopes.add(new InventoryScope(warehouse.getId(), item.getProductType(), item.getProductName()));
        }
        lockInventoryScopes(affectedScopes);

        existing.setWarehouse(warehouse);
        existing.setCounterpartyName(normalizeName(request.counterpartyName()));
        existing.setCounterpartyPhone(trim(request.counterpartyPhone()));
        existing.setCounterpartyProvince(trim(request.counterpartyProvince()));
        existing.setCounterpartyCity(trim(request.counterpartyCity()));
        existing.setCounterpartyCounty(trim(request.counterpartyCounty()));
        existing.setCounterpartyAddressDetail(trim(request.counterpartyAddressDetail()));
        existing.setTotalAmount(totalAmount);
        existing.setPurchasedAt(request.purchasedAt());
        existing.setRemark(trim(request.remark()));
        purchaseOrderMapper.update(existing);

        purchaseOrderItemMapper.deleteByPurchaseOrderId(id);
        inventoryTransactionMapper.deleteByBusiness(BusinessType.PURCHASE, id);
        for (PurchaseOrderItem item : updatedItems) {
            item.setPurchaseOrderId(id);
            purchaseOrderItemMapper.insert(item);
            inventoryTransactionMapper.insert(transaction(existing, item));
        }
        for (InventoryScope scope : affectedScopes) {
            inventoryService.rebuildScope(
                    warehouseService.requireWarehouse(scope.warehouseId()), scope.productType(), scope.productName()
            );
        }
        return toResponse(purchaseOrderMapper.findById(id));
    }

    public PurchaseResponse toResponse(PurchaseOrder order) {
        BigDecimal offsetAmount = offsetAmount(order.getId());
        return new PurchaseResponse(
                order.getId(), order.getOrderNo(), order.getWarehouse().getId(), order.getWarehouse().getName(),
                order.getCounterpartyName(), order.getCounterpartyPhone(), order.getCounterpartyProvince(), order.getCounterpartyCity(),
                order.getCounterpartyCounty(), order.getCounterpartyAddressDetail(), addressDisplay(order.getCounterpartyProvince(), order.getCounterpartyCity(), order.getCounterpartyCounty(), order.getCounterpartyAddressDetail()),
                order.getTotalAmount(), offsetAmount, order.getTotalAmount().subtract(offsetAmount).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP),
                items(order).stream().map(this::toItemResponse).toList(), order.getPurchasedAt(), order.getRemark(), order.getCreatedAt()
        );
    }

    private PurchaseItemBuild toItem(CreatePurchaseItemRequest request) {
        ProductUnit unit = productUnitService.requireEnabledUnit(request.unitName());
        UnitConversion conversion = UnitConversion.from(request.quantity(), unit.getName(), unit.getUnitToJin(), request.unitPrice(), request.weightJin(), request.pricePerJin());
        PurchaseOrderItem item = new PurchaseOrderItem();
        item.setProductType(productCategoryService.requireEnabledCode(request.productType()));
        if ("OTHER".equals(item.getProductType())) throw new BusinessException("其他类货品仅可用于销售扣减项目");
        item.setProductName(normalizeName(request.productName()));
        if (item.getProductName().isBlank()) throw new BusinessException("货品名称不能为空");
        productService.requireEnabledProduct(item.getProductType(), item.getProductName());
        item.setQuantity(conversion.quantity());
        item.setUnitName(conversion.unitName());
        item.setUnitToJin(conversion.unitToJin());
        item.setUnitPrice(conversion.unitPrice());
        item.setWeightJin(conversion.weightJin());
        BigDecimal requestedAmount = request.totalAmount().setScale(2, RoundingMode.HALF_UP);
        item.setPricePerJin(requestedAmount.divide(conversion.weightJin(), 4, RoundingMode.HALF_UP));
        item.setTotalAmount(requestedAmount);
        return new PurchaseItemBuild(item, conversion.totalAmount());
    }

    private PurchaseItemResponse toItemResponse(PurchaseOrderItem item) {
        return new PurchaseItemResponse(item.getId(), item.getProductType(), productCategoryService.labelOf(item.getProductType()), item.getProductName(), item.getQuantity(), item.getUnitName(), item.getUnitToJin(), item.getUnitPrice(), item.getWeightJin(), item.getPricePerJin(), item.getTotalAmount());
    }

    private InventoryTransaction transaction(PurchaseOrder order, PurchaseOrderItem item) {
        InventoryTransaction transaction = new InventoryTransaction();
        transaction.setTransactionType(TransactionType.INBOUND);
        transaction.setBusinessType(BusinessType.PURCHASE);
        transaction.setBusinessId(order.getId());
        transaction.setProductType(item.getProductType());
        transaction.setProductName(item.getProductName());
        transaction.setWarehouse(order.getWarehouse());
        transaction.setWeightJin(item.getWeightJin());
        transaction.setPricePerJin(item.getPricePerJin());
        transaction.setOccurredAt(LocalDateTime.of(order.getPurchasedAt(), LocalTime.now()));
        transaction.setRemark("采购入库");
        return transaction;
    }

    private void settleSelectedSales(PurchaseOrder purchase, CreatePurchaseRequest request) {
        List<Long> ids = request.saleOrderIds() == null ? List.of() : request.saleOrderIds().stream().distinct().toList();
        if (ids.isEmpty()) {
            if (request.offsetAmount() != null) throw new BusinessException("未选择销售单，不能填写抵扣金额");
            return;
        }
        if (request.offsetAmount() == null) throw new BusinessException("请选择抵扣金额");
        if (purchase.getCounterpartyPhone() == null || purchase.getCounterpartyPhone().isBlank()) throw new BusinessException("抵扣销售欠款时必须填写客户手机号");

        BigDecimal offset = request.offsetAmount().setScale(2, RoundingMode.HALF_UP);
        if (offset.compareTo(purchase.getTotalAmount()) > 0) throw new BusinessException("抵扣金额不能超过本次采购金额");
        List<SaleOrder> orders = ids.stream().sorted().map(saleOrderMapper::findByIdForUpdate).toList();
        if (orders.stream().anyMatch(order -> order == null)) throw new BusinessException("选择的销售单不存在");
        if (orders.stream().anyMatch(order -> !purchase.getCounterpartyPhone().equals(order.getBuyerPhone()))) throw new BusinessException("只能抵扣相同手机号客户的销售欠款");

        List<SaleOrder> sortedOrders = orders.stream().sorted((left, right) -> {
            int dateOrder = left.getSoldAt().compareTo(right.getSoldAt());
            return dateOrder != 0 ? dateOrder : left.getId().compareTo(right.getId());
        }).toList();
        BigDecimal outstanding = sortedOrders.stream().map(order -> order.getTotalAmount().subtract(settledAmount(order.getId())).max(BigDecimal.ZERO)).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (offset.compareTo(outstanding) > 0) throw new BusinessException("抵扣金额不能超过已选销售单的未结算金额");

        BigDecimal remaining = offset;
        for (SaleOrder order : sortedOrders) {
            BigDecimal unpaid = order.getTotalAmount().subtract(settledAmount(order.getId())).max(BigDecimal.ZERO);
            BigDecimal amount = remaining.min(unpaid).setScale(2, RoundingMode.HALF_UP);
            if (amount.compareTo(BigDecimal.ZERO) <= 0) continue;
            SaleSettlement settlement = new SaleSettlement();
            settlement.setSaleOrderId(order.getId());
            settlement.setPurchaseOrderId(purchase.getId());
            settlement.setAmount(amount);
            settlement.setChannel("PURCHASE_OFFSET");
            settlement.setSettledAt(LocalDateTime.of(purchase.getPurchasedAt(), LocalTime.now()));
            settlement.setRemark("采购单 " + purchase.getOrderNo() + " 抵扣");
            saleSettlementMapper.insert(settlement);
            remaining = remaining.subtract(amount);
            if (remaining.compareTo(BigDecimal.ZERO) == 0) break;
        }
    }

    private BigDecimal settledAmount(Long saleOrderId) { BigDecimal value = saleSettlementMapper.sumAmountBySaleOrderId(saleOrderId); return value == null ? BigDecimal.ZERO : value.setScale(2, RoundingMode.HALF_UP); }
    private BigDecimal offsetAmount(Long purchaseOrderId) { BigDecimal value = saleSettlementMapper.sumAmountByPurchaseOrderId(purchaseOrderId); return value == null ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP) : value.setScale(2, RoundingMode.HALF_UP); }
    private List<PurchaseOrderItem> items(PurchaseOrder order) { return order.getItems() == null ? List.of() : order.getItems(); }
    private String cleanKeyword(String value) { return value == null || value.isBlank() ? null : value.trim(); }
    private String normalizeName(String value) { return value == null ? "" : value.trim(); }
    private String trim(String value) { return value == null ? null : value.trim(); }
    private String addressDisplay(String province, String city, String county, String detail) { String value = blankToEmpty(province) + blankToEmpty(city) + blankToEmpty(county) + blankToEmpty(detail); return value.isBlank() ? null : value; }
    private String blankToEmpty(String value) { return value == null ? "" : value.trim(); }
    private String appendOriginalAmountRemark(String remark, BigDecimal originalAmount, BigDecimal actualAmount) {
        String base = trim(remark);
        if (originalAmount.compareTo(actualAmount) == 0) return base;
        String note = "原金额：" + originalAmount.setScale(2, RoundingMode.HALF_UP).toPlainString() + "元";
        return base == null || base.isBlank() ? note : base + "；" + note;
    }
    private void lockInventoryScopes(LinkedHashSet<InventoryScope> scopes) {
        scopes.stream()
                .sorted(Comparator.comparing(InventoryScope::warehouseId)
                        .thenComparing(InventoryScope::productType)
                        .thenComparing(InventoryScope::productName))
                .forEach(scope -> inventoryService.lockScope(
                        warehouseService.requireWarehouse(scope.warehouseId()), scope.productType(), scope.productName()
                ));
    }
    private record PurchaseItemBuild(PurchaseOrderItem item, BigDecimal originalAmount) { }
    private record InventoryScope(Long warehouseId, String productType, String productName) { }
}
