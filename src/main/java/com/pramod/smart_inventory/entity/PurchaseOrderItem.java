package com.pramod.smart_inventory.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(
    name = "purchase_order_items",
    indexes = {
      @Index(name = "idx_po_item_order", columnList = "purchase_order_id"),
      @Index(name = "idx_po_item_product", columnList = "product_id")
    })
public class PurchaseOrderItem {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "purchase_order_id", nullable = false)
  private PurchaseOrder purchaseOrder;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "product_id", nullable = false)
  private Product product;

  @Column(nullable = false)
  private Integer quantityOrdered;

  @Column(nullable = false)
  private Integer quantityReceived = 0;

  @Column(nullable = false, precision = 12, scale = 2)
  private BigDecimal unitCost;

  @Column(nullable = false, precision = 12, scale = 2)
  private BigDecimal lineTotal;

  public PurchaseOrderItem() {}

  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public PurchaseOrder getPurchaseOrder() {
    return purchaseOrder;
  }

  public void setPurchaseOrder(PurchaseOrder purchaseOrder) {
    this.purchaseOrder = purchaseOrder;
  }

  public Product getProduct() {
    return product;
  }

  public void setProduct(Product product) {
    this.product = product;
  }

  public Integer getQuantityOrdered() {
    return quantityOrdered;
  }

  public void setQuantityOrdered(Integer quantityOrdered) {
    this.quantityOrdered = quantityOrdered;
  }

  public Integer getQuantityReceived() {
    return quantityReceived;
  }

  public void setQuantityReceived(Integer quantityReceived) {
    this.quantityReceived = quantityReceived;
  }

  public BigDecimal getUnitCost() {
    return unitCost;
  }

  public void setUnitCost(BigDecimal unitCost) {
    this.unitCost = unitCost;
  }

  public BigDecimal getLineTotal() {
    return lineTotal;
  }

  public void setLineTotal(BigDecimal lineTotal) {
    this.lineTotal = lineTotal;
  }

  @Transient
  public Integer getRemainingQuantity() {
    return quantityOrdered - quantityReceived;
  }
}
