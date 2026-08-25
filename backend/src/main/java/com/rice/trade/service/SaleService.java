package com.rice.trade.service;

import com.rice.trade.dto.CreateSaleItemRequest;
import com.rice.trade.dto.CreateSaleRequest;
import com.rice.trade.dto.CreateSaleSettlementRequest;
import com.rice.trade.dto.PageResponse;
import com.rice.trade.dto.SaleCustomerProfileResponse;
import com.rice.trade.dto.SaleItemResponse;
import com.rice.trade.dto.SaleResponse;
import com.rice.trade.dto.SaleSettlementResponse;
import com.rice.trade.entity.InventoryItem;
import com.rice.trade.entity.InventoryTransaction;
import com.rice.trade.entity.PurchaseOrder;
import com.rice.trade.entity.ProductUnit;
import com.rice.trade.entity.SaleOrder;
import com.rice.trade.entity.SaleOrderItem;
import com.rice.trade.entity.SaleSettlement;
import com.rice.trade.entity.Warehouse;
import com.rice.trade.enums.BusinessType;
import com.rice.trade.enums.TransactionType;
import com.rice.trade.exception.BusinessException;
import com.rice.trade.exception.ResourceNotFoundException;
import com.rice.trade.mapper.InventoryTransactionMapper;
import com.rice.trade.mapper.PurchaseOrderMapper;
import com.rice.trade.mapper.SaleOrderItemMapper;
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
public class SaleService {
    private final SaleOrderMapper saleOrderMapper;
    private final SaleOrderItemMapper saleOrderItemMapper;
    private final SaleSettlementMapper saleSettlementMapper;
    private final InventoryTransactionMapper inventoryTransactionMapper;
    private final WarehouseService warehouseService;
    private final InventoryService inventoryService;
    private final ProductCategoryService productCategoryService;
    private final ProductService productService;
    private final ProductUnitService productUnitService;
    private final PurchaseOrderMapper purchaseOrderMapper;

    public SaleService(SaleOrderMapper saleOrderMapper, SaleOrderItemMapper saleOrderItemMapper, SaleSettlementMapper saleSettlementMapper, InventoryTransactionMapper inventoryTransactionMapper, WarehouseService warehouseService, InventoryService inventoryService, ProductCategoryService productCategoryService, ProductService productService, ProductUnitService productUnitService, PurchaseOrderMapper purchaseOrderMapper) {
        this.saleOrderMapper = saleOrderMapper;
        this.saleOrderItemMapper = saleOrderItemMapper;
        this.saleSettlementMapper = saleSettlementMapper;
        this.inventoryTransactionMapper = inventoryTransactionMapper;
        this.warehouseService = warehouseService;
        this.inventoryService = inventoryService;
        this.productCategoryService = productCategoryService;
        this.productService = productService;
        this.productUnitService = productUnitService;
        this.purchaseOrderMapper = purchaseOrderMapper;
    }

    @Transactional(readOnly = true)
    public PageResponse<SaleResponse> search(
            String productType,
            Long warehouseId,
            String keyword,
            int page,
            int size
    ) {
        int normalizedPage = Math.max(1, page);
        int normalizedSize = Math.min(100, Math.max(1, size));
        String normalizedKeyword = cleanKeyword(keyword);
        long total = saleOrderMapper.countSearch(productType, warehouseId, normalizedKeyword);
        List<SaleResponse> items = total == 0 ? List.of() : saleOrderMapper.searchPage(
                productType,
                warehouseId,
                normalizedKeyword,
                (long) (normalizedPage - 1) * normalizedSize,
                normalizedSize
        ).stream().map(this::toResponse).toList();
        return PageResponse.of(items, normalizedPage, normalizedSize, total);
    }

    @Transactional(readOnly = true)
    public SaleResponse findById(Long id) {
        SaleOrder order = saleOrderMapper.findById(id);
        if (order == null) throw new ResourceNotFoundException("销售记录不存在：" + id);
        return toResponse(order);
    }

    @Transactional(readOnly = true)
    public List<SaleResponse> searchUnsettled(String phone) {
        List<SaleOrder> orders = phone == null || phone.isBlank() ? saleOrderMapper.search(null, null, null) : saleOrderMapper.findByBuyerPhone(phone.trim());
        return orders.stream().map(this::toResponse).filter(order -> order.unsettledAmount().compareTo(BigDecimal.ZERO) > 0).sorted((left, right) -> {
            int dateOrder = left.soldAt().compareTo(right.soldAt());
            return dateOrder != 0 ? dateOrder : left.id().compareTo(right.id());
        }).toList();
    }

    @Transactional(readOnly = true)
    public SaleCustomerProfileResponse findPersonalCustomerProfile(String phone, String name) {
        String normalizedPhone = trim(phone);
        String normalizedName = trim(name);
        if ((normalizedPhone == null || normalizedPhone.isBlank()) && (normalizedName == null || normalizedName.isBlank())) return null;
        SaleOrder sale = normalizedPhone != null && !normalizedPhone.isBlank()
                ? saleOrderMapper.findByBuyerPhoneAndType(normalizedPhone, "PERSONAL").stream().findFirst().orElse(null)
                : saleOrderMapper.findByBuyerNameAndType(normalizedName, "PERSONAL").stream().findFirst().orElse(null);
        PurchaseOrder purchase = normalizedPhone != null && !normalizedPhone.isBlank()
                ? purchaseOrderMapper.findByCounterpartyPhone(normalizedPhone).stream().findFirst().orElse(null)
                : purchaseOrderMapper.findByCounterpartyName(normalizedName).stream().findFirst().orElse(null);
        if (sale == null && purchase == null) return null;
        if (purchase != null && (sale == null || purchase.getPurchasedAt().isAfter(sale.getSoldAt()))) {
            return new SaleCustomerProfileResponse(purchase.getCounterpartyName(), null, purchase.getCounterpartyPhone(), purchase.getCounterpartyProvince(), purchase.getCounterpartyCity(), purchase.getCounterpartyCounty(), purchase.getCounterpartyAddressDetail());
        }
        return new SaleCustomerProfileResponse(sale.getBuyerName(), sale.getBuyerContactName(), sale.getBuyerPhone(), sale.getBuyerProvince(), sale.getBuyerCity(), sale.getBuyerCounty(), sale.getBuyerAddressDetail());
    }

    @Transactional
    public SaleResponse create(CreateSaleRequest request) {
        Warehouse warehouse = warehouseService.requireWarehouse(request.warehouseId());
        List<SaleItemBuild> builds = request.items().stream().map(item -> toItem(item, warehouse)).toList();
        List<SaleOrderItem> items = builds.stream().map(SaleItemBuild::item).toList();
        BigDecimal totalAmount = items.stream().map(SaleOrderItem::getTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
        BigDecimal originalTotalAmount = builds.stream().map(SaleItemBuild::originalAmount).reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
        LinkedHashSet<InventoryScope> inventoryScopes = new LinkedHashSet<>();
        items.stream().filter(item -> !"OTHER".equals(item.getProductType())).forEach(item -> inventoryScopes.add(
                new InventoryScope(warehouse.getId(), item.getProductType(), item.getProductName())
        ));
        lockInventoryScopes(inventoryScopes);

        SaleOrder order = new SaleOrder();
        order.setWarehouse(warehouse);
        order.setBuyerType(normalizeBuyerType(request.buyerType()));
        order.setBuyerName(normalizeName(request.buyerName()));
        order.setBuyerContactName(trim(request.buyerContactName()));
        order.setBuyerPhone(trim(request.buyerPhone()));
        order.setBuyerProvince(trim(request.buyerProvince()));
        order.setBuyerCity(trim(request.buyerCity()));
        order.setBuyerCounty(trim(request.buyerCounty()));
        order.setBuyerAddressDetail(trim(request.buyerAddressDetail()));
        order.setTotalAmount(totalAmount);
        order.setSoldAt(request.soldAt());
        order.setRemark(appendOriginalAmountRemark(request.remark(), originalTotalAmount, totalAmount));
        saleOrderMapper.insert(order);

        for (SaleOrderItem item : items) {
            item.setSaleOrderId(order.getId());
            saleOrderItemMapper.insert(item);
            if (!"OTHER".equals(item.getProductType())) {
                inventoryService.decrease(warehouse, item.getProductType(), item.getProductName(), item.getWeightJin());
                inventoryTransactionMapper.insert(transaction(order, item));
            }
        }
        return toResponse(saleOrderMapper.findById(order.getId()));
    }

    @Transactional
    public SaleResponse update(Long id, CreateSaleRequest request) {
        SaleOrder existing = saleOrderMapper.findByIdForUpdate(id);
        if (existing == null) throw new ResourceNotFoundException("销售记录不存在：" + id);

        Warehouse warehouse = warehouseService.requireWarehouse(request.warehouseId());
        List<SaleItemBuild> builds = request.items().stream().map(item -> toItem(item, warehouse)).toList();
        List<SaleOrderItem> updatedItems = builds.stream().map(SaleItemBuild::item).toList();
        BigDecimal totalAmount = updatedItems.stream().map(SaleOrderItem::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
        BigDecimal settled = settledAmount(id);
        if (totalAmount.compareTo(settled) < 0) {
            throw new BusinessException("销售金额不能低于已结算金额 " + settled);
        }

        LinkedHashSet<InventoryScope> affectedScopes = new LinkedHashSet<>();
        for (SaleOrderItem item : items(existing)) {
            if (!"OTHER".equals(item.getProductType())) {
                affectedScopes.add(new InventoryScope(existing.getWarehouse().getId(), item.getProductType(), item.getProductName()));
            }
        }
        for (SaleOrderItem item : updatedItems) {
            if (!"OTHER".equals(item.getProductType())) {
                affectedScopes.add(new InventoryScope(warehouse.getId(), item.getProductType(), item.getProductName()));
            }
        }
        lockInventoryScopes(affectedScopes);

        existing.setWarehouse(warehouse);
        existing.setBuyerType(normalizeBuyerType(request.buyerType()));
        existing.setBuyerName(normalizeName(request.buyerName()));
        existing.setBuyerContactName(trim(request.buyerContactName()));
        existing.setBuyerPhone(trim(request.buyerPhone()));
        existing.setBuyerProvince(trim(request.buyerProvince()));
        existing.setBuyerCity(trim(request.buyerCity()));
        existing.setBuyerCounty(trim(request.buyerCounty()));
        existing.setBuyerAddressDetail(trim(request.buyerAddressDetail()));
        existing.setTotalAmount(totalAmount);
        existing.setSoldAt(request.soldAt());
        existing.setRemark(trim(request.remark()));
        saleOrderMapper.update(existing);

        saleOrderItemMapper.deleteBySaleOrderId(id);
        inventoryTransactionMapper.deleteByBusiness(BusinessType.SALE, id);
        for (SaleOrderItem item : updatedItems) {
            item.setSaleOrderId(id);
            saleOrderItemMapper.insert(item);
            if (!"OTHER".equals(item.getProductType())) {
                inventoryTransactionMapper.insert(transaction(existing, item));
            }
        }
        for (InventoryScope scope : affectedScopes) {
            inventoryService.rebuildScope(
                    warehouseService.requireWarehouse(scope.warehouseId()), scope.productType(), scope.productName()
            );
        }
        return toResponse(saleOrderMapper.findById(id));
    }

    @Transactional
    public SaleResponse createSettlement(Long saleOrderId, CreateSaleSettlementRequest request) {
        SaleOrder order = saleOrderMapper.findByIdForUpdate(saleOrderId);
        if (order == null) throw new ResourceNotFoundException("销售记录不存在：" + saleOrderId);
        BigDecimal amount = request.amount().setScale(2, RoundingMode.HALF_UP);
        BigDecimal currentSettled = settledAmount(saleOrderId);
        if (currentSettled.add(amount).compareTo(order.getTotalAmount()) > 0) throw new BusinessException("结账金额不能超过销售总金额，剩余未结账 " + order.getTotalAmount().subtract(currentSettled).setScale(2, RoundingMode.HALF_UP));

        SaleSettlement settlement = new SaleSettlement();
        settlement.setSaleOrderId(saleOrderId);
        settlement.setAmount(amount);
        settlement.setChannel(normalizeChannel(request.channel()));
        settlement.setSettledAt(request.settledAt() == null ? LocalDateTime.now() : request.settledAt());
        settlement.setRemark(trim(request.remark()));
        saleSettlementMapper.insert(settlement);
        return toResponse(saleOrderMapper.findById(saleOrderId));
    }

    public SaleResponse toResponse(SaleOrder order) {
        List<SaleSettlementResponse> settlements = saleSettlementMapper.findBySaleOrderId(order.getId()).stream().map(this::toSettlementResponse).toList();
        BigDecimal settledAmount = settlements.stream().map(SaleSettlementResponse::amount).reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
        BigDecimal unsettledAmount = order.getTotalAmount().subtract(settledAmount).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        String settlementStatus = settlementStatus(settledAmount, order.getTotalAmount());
        return new SaleResponse(
                order.getId(), null, null, null, order.getWarehouse().getId(), order.getWarehouse().getName(),
                order.getBuyerType(), order.getBuyerName(), order.getBuyerContactName(), order.getBuyerPhone(),
                order.getBuyerProvince(), order.getBuyerCity(), order.getBuyerCounty(), order.getBuyerAddressDetail(), addressDisplay(order.getBuyerProvince(), order.getBuyerCity(), order.getBuyerCounty(), order.getBuyerAddressDetail()),
                null, null, null, null, null, null, order.getTotalAmount(), settledAmount, unsettledAmount,
                settlementStatus, settlementStatusLabel(settlementStatus), settlementChannels(settlements), settlements,
                items(order).stream().map(this::toItemResponse).toList(), order.getSoldAt(), order.getRemark(), order.getCreatedAt()
        );
    }

    private SaleItemBuild toItem(CreateSaleItemRequest request, Warehouse warehouse) {
        String productType = productCategoryService.requireEnabledCode(request.productType());
        if ("OTHER".equals(productType)) return toOtherItem(request);
        ProductUnit unit = productUnitService.requireEnabledUnit(request.unitName());
        UnitConversion conversion = UnitConversion.from(request.quantity(), unit.getName(), unit.getUnitToJin(), request.unitPrice(), request.weightJin(), request.pricePerJin());
        if (request.inventoryItemId() == null) throw new BusinessException("库存来源不能为空");
        InventoryItem inventoryItem = inventoryService.requireItem(request.inventoryItemId());
        if (!warehouse.getId().equals(inventoryItem.getWarehouse().getId())) throw new BusinessException("所有货品必须来自所选出库仓库");
        if (!productType.equals(inventoryItem.getProductType())) throw new BusinessException("库存来源与货品类型不一致");
        productService.requireEnabledProduct(productType, inventoryItem.getProductName());

        SaleOrderItem item = new SaleOrderItem();
        item.setInventoryItemId(inventoryItem.getId());
        item.setProductType(productType);
        item.setProductName(inventoryItem.getProductName());
        item.setQuantity(conversion.quantity());
        item.setUnitName(conversion.unitName());
        item.setUnitToJin(conversion.unitToJin());
        item.setUnitPrice(conversion.unitPrice());
        item.setWeightJin(conversion.weightJin());
        BigDecimal requestedAmount = requirePositiveAmount(request.totalAmount());
        item.setPricePerJin(requestedAmount.divide(conversion.weightJin(), 4, RoundingMode.HALF_UP));
        item.setTotalAmount(requestedAmount);
        return new SaleItemBuild(item, conversion.totalAmount());
    }

    private SaleItemBuild toOtherItem(CreateSaleItemRequest request) {
        ProductUnit unit = productUnitService.requireEnabledUnit(request.unitName());
        BigDecimal quantity = requirePositive(request.quantity(), "数量不能为空且必须大于0").setScale(2, RoundingMode.HALF_UP);
        BigDecimal unitToJin = unit.getUnitToJin().setScale(4, RoundingMode.HALF_UP);
        BigDecimal unitPrice = request.unitPrice();
        if (unitPrice == null || unitPrice.compareTo(BigDecimal.ZERO) >= 0) throw new BusinessException("其他类扣减项目的单位价格必须小于0");
        BigDecimal calculatedAmount = quantity.multiply(unitPrice).setScale(2, RoundingMode.HALF_UP);
        BigDecimal requestedAmount = request.totalAmount().setScale(2, RoundingMode.HALF_UP);
        if (requestedAmount.compareTo(BigDecimal.ZERO) >= 0) throw new BusinessException("其他类扣减项目的金额必须小于0");
        String productName = normalizeName(request.productName());
        if (productName.isBlank()) throw new BusinessException("请选择其他类货品");
        productService.requireEnabledProduct("OTHER", productName);

        SaleOrderItem item = new SaleOrderItem();
        item.setProductType("OTHER");
        item.setProductName(productName);
        item.setQuantity(quantity);
        item.setUnitName(unit.getName());
        item.setUnitToJin(unitToJin);
        item.setUnitPrice(unitPrice.setScale(4, RoundingMode.HALF_UP));
        item.setWeightJin(quantity.multiply(unitToJin).setScale(2, RoundingMode.HALF_UP));
        item.setPricePerJin(requestedAmount.divide(item.getWeightJin(), 4, RoundingMode.HALF_UP));
        item.setTotalAmount(requestedAmount);
        return new SaleItemBuild(item, calculatedAmount);
    }

    private SaleItemResponse toItemResponse(SaleOrderItem item) {
        return new SaleItemResponse(item.getId(), item.getInventoryItemId(), item.getProductType(), productCategoryService.labelOf(item.getProductType()), item.getProductName(), item.getQuantity(), item.getUnitName(), item.getUnitToJin(), item.getUnitPrice(), item.getWeightJin(), item.getPricePerJin(), item.getTotalAmount());
    }

    private InventoryTransaction transaction(SaleOrder order, SaleOrderItem item) {
        InventoryTransaction transaction = new InventoryTransaction();
        transaction.setTransactionType(TransactionType.OUTBOUND);
        transaction.setBusinessType(BusinessType.SALE);
        transaction.setBusinessId(order.getId());
        transaction.setProductType(item.getProductType());
        transaction.setProductName(item.getProductName());
        transaction.setWarehouse(order.getWarehouse());
        transaction.setWeightJin(item.getWeightJin());
        transaction.setPricePerJin(item.getPricePerJin());
        transaction.setOccurredAt(LocalDateTime.of(order.getSoldAt(), LocalTime.now()));
        transaction.setRemark("销售出库");
        return transaction;
    }

    private SaleSettlementResponse toSettlementResponse(SaleSettlement settlement) { return new SaleSettlementResponse(settlement.getId(), settlement.getSaleOrderId(), settlement.getAmount(), settlement.getChannel(), channelLabel(settlement.getChannel()), settlement.getSettledAt(), settlement.getRemark(), settlement.getCreatedAt()); }
    private BigDecimal settledAmount(Long saleOrderId) { BigDecimal amount = saleSettlementMapper.sumAmountBySaleOrderId(saleOrderId); return amount == null ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP) : amount.setScale(2, RoundingMode.HALF_UP); }
    private String settlementChannels(List<SaleSettlementResponse> settlements) { LinkedHashSet<String> labels = new LinkedHashSet<>(); for (SaleSettlementResponse settlement : settlements) labels.add(settlement.channelLabel()); return labels.isEmpty() ? "-" : String.join("、", labels); }
    private String normalizeChannel(String channel) { String normalized = channel == null ? "" : channel.trim().toUpperCase(); return switch (normalized) { case "BANK_CARD", "TRANSFER", "CASH", "OTHER", "PURCHASE_OFFSET" -> normalized; default -> throw new BusinessException("结账渠道不支持：" + channel); }; }
    private String normalizeBuyerType(String buyerType) { String normalized = buyerType == null ? "PERSONAL" : buyerType.trim().toUpperCase(); return switch (normalized) { case "PERSONAL", "COMPANY" -> normalized; default -> throw new BusinessException("客户类型不支持：" + buyerType); }; }
    private String channelLabel(String channel) { return switch (channel) { case "BANK_CARD" -> "银行卡"; case "TRANSFER" -> "微信/支付宝转账"; case "CASH" -> "现金"; case "PURCHASE_OFFSET" -> "采购抵扣"; default -> "其他"; }; }
    private String settlementStatus(BigDecimal settledAmount, BigDecimal totalAmount) { if (settledAmount.compareTo(BigDecimal.ZERO) <= 0) return "UNSETTLED"; if (settledAmount.compareTo(totalAmount) >= 0) return "SETTLED"; return "PARTIALLY_SETTLED"; }
    private String settlementStatusLabel(String status) { return switch (status) { case "SETTLED" -> "已结算"; case "PARTIALLY_SETTLED" -> "部分结算"; default -> "未结算"; }; }
    private List<SaleOrderItem> items(SaleOrder order) { return order.getItems() == null ? List.of() : order.getItems(); }
    private String cleanKeyword(String value) { return value == null || value.isBlank() ? null : value.trim(); }
    private String normalizeName(String value) { return value == null ? "" : value.trim(); }
    private String trim(String value) { return value == null ? null : value.trim(); }
    private String addressDisplay(String province, String city, String county, String detail) { String value = blankToEmpty(province) + blankToEmpty(city) + blankToEmpty(county) + blankToEmpty(detail); return value.isBlank() ? null : value; }
    private String blankToEmpty(String value) { return value == null ? "" : value.trim(); }
    private BigDecimal requirePositiveAmount(BigDecimal value) { if (value == null || value.compareTo(BigDecimal.ZERO) <= 0) throw new BusinessException("销售金额必须大于0"); return value.setScale(2, RoundingMode.HALF_UP); }
    private BigDecimal requirePositive(BigDecimal value, String message) { if (value == null || value.compareTo(BigDecimal.ZERO) <= 0) throw new BusinessException(message); return value; }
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
    private record SaleItemBuild(SaleOrderItem item, BigDecimal originalAmount) { }
    private record InventoryScope(Long warehouseId, String productType, String productName) { }
}
