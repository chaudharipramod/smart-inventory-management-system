package com.pramod.smart_inventory.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "stock_movements",
    indexes = {
      @Index(name = "idx_stock_movement_product", columnList = "product_id"),
      @Index(name = "idx_stock_movement_created", columnList = "created_at")
    })
public class StockMovement {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "product_id", nullable = false)
  private Product product;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private MovementType movementType;

  @Column(nullable = false)
  private Integer quantity;

  @Column(nullable = false)
  private Integer previousQuantity;

  @Column(nullable = false)
  private Integer newQuantity;

  @Column(length = 500)
  private String note;

  @Column(nullable = false, updatable = false)
  private LocalDateTime createdAt;

  @PrePersist
  protected void onCreate() {
    createdAt = LocalDateTime.now();
  }

  public StockMovement() {}

  public Long getId() {
    return id;
  }

  public Product getProduct() {
    return product;
  }

  public void setProduct(Product product) {
    this.product = product;
  }

  public MovementType getMovementType() {
    return movementType;
  }

  public void setMovementType(MovementType movementType) {
    this.movementType = movementType;
  }

  public Integer getQuantity() {
    return quantity;
  }

  public void setQuantity(Integer quantity) {
    this.quantity = quantity;
  }

  public Integer getPreviousQuantity() {
    return previousQuantity;
  }

  public void setPreviousQuantity(Integer previousQuantity) {
    this.previousQuantity = previousQuantity;
  }

  public Integer getNewQuantity() {
    return newQuantity;
  }

  public void setNewQuantity(Integer newQuantity) {
    this.newQuantity = newQuantity;
  }

  public String getNote() {
    return note;
  }

  public void setNote(String note) {
    this.note = note;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }
}
