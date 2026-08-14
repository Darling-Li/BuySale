package com.rice.trade.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class SaleOrderItem {
    private Long id;
    private Long saleOrderId;
    private Long inventoryItemId;
    private String productType;
    private String productName;
    private BigDecimal quantity;
    private String unitName;
    private BigDecimal unitToJin;
    private BigDecimal unitPrice;
    private BigDecimal weightJin;
    private BigDecimal pricePerJin;
    private BigDecimal totalAmount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getSaleOrderId() { return saleOrderId; }
    public void setSaleOrderId(Long saleOrderId) { this.saleOrderId = saleOrderId; }
    public Long getInventoryItemId() { return inventoryItemId; }
    public void setInventoryItemId(Long inventoryItemId) { this.inventoryItemId = inventoryItemId; }
    public String getProductType() { return productType; }
    public void setProductType(String productType) { this.productType = productType; }
    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }
    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
    public String getUnitName() { return unitName; }
    public void setUnitName(String unitName) { this.unitName = unitName; }
    public BigDecimal getUnitToJin() { return unitToJin; }
    public void setUnitToJin(BigDecimal unitToJin) { this.unitToJin = unitToJin; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
    public BigDecimal getWeightJin() { return weightJin; }
    public void setWeightJin(BigDecimal weightJin) { this.weightJin = weightJin; }
    public BigDecimal getPricePerJin() { return pricePerJin; }
    public void setPricePerJin(BigDecimal pricePerJin) { this.pricePerJin = pricePerJin; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
