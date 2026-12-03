package com.pramod.smart_inventory.service;

import com.pramod.smart_inventory.dto.StockMovementRequest;
import com.pramod.smart_inventory.dto.StockMovementResponse;
import com.pramod.smart_inventory.entity.Product;
import com.pramod.smart_inventory.entity.StockMovement;
import com.pramod.smart_inventory.repository.ProductRepository;
import com.pramod.smart_inventory.repository.StockMovementRepository;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class StockManagementService {

  private final ProductRepository productRepository;
  private final StockMovementRepository stockMovementRepository;

  public StockManagementService(
      ProductRepository productRepository, StockMovementRepository stockMovementRepository) {

    this.productRepository = productRepository;
    this.stockMovementRepository = stockMovementRepository;
  }

  public StockMovementResponse processStockMovement(StockMovementRequest request) {

    validateRequest(request);

    Product product =
        productRepository
            .findByIdForUpdate(request.productId())
            .orElseThrow(
                () -> new EntityNotFoundException("Product not found: " + request.productId()));

    int previousQuantity = product.getQuantity();

    if (previousQuantity < 0) {
      throw new IllegalStateException("Product has an invalid negative stock quantity");
    }

    int requestedQuantity = request.quantity();
    int newQuantity;
    int movementQuantity;

    switch (request.movementType()) {
      case STOCK_IN -> {
        requirePositiveQuantity(requestedQuantity);

        newQuantity = Math.addExact(previousQuantity, requestedQuantity);

        movementQuantity = requestedQuantity;
      }

      case STOCK_OUT -> {
        requirePositiveQuantity(requestedQuantity);

        if (requestedQuantity > previousQuantity) {
          throw new IllegalArgumentException(
              "Insufficient stock. Available quantity: " + previousQuantity);
        }

        newQuantity = previousQuantity - requestedQuantity;
        movementQuantity = requestedQuantity;
      }

      case ADJUSTMENT -> {
        newQuantity = requestedQuantity;

        if (newQuantity == previousQuantity) {
          throw new IllegalArgumentException("Adjustment quantity is the same as current stock");
        }

        movementQuantity = Math.abs(newQuantity - previousQuantity);
      }

      default -> throw new IllegalArgumentException("Unsupported stock movement type");
    }

    product.setQuantity(newQuantity);
    productRepository.save(product);

    StockMovement movement = new StockMovement();

    movement.setProduct(product);
    movement.setMovementType(request.movementType());
    movement.setQuantity(movementQuantity);
    movement.setPreviousQuantity(previousQuantity);
    movement.setNewQuantity(newQuantity);
    movement.setNote(normalizeNote(request.note()));

    StockMovement savedMovement = stockMovementRepository.save(movement);

    return mapToResponse(savedMovement);
  }

  @Transactional(readOnly = true)
  public Page<StockMovementResponse> getProductStockHistory(Long productId, Pageable pageable) {

    if (productId == null || productId <= 0) {
      throw new IllegalArgumentException("Product ID must be positive");
    }

    if (!productRepository.existsById(productId)) {
      throw new EntityNotFoundException("Product not found: " + productId);
    }

    return stockMovementRepository.findByProductId(productId, pageable).map(this::mapToResponse);
  }

  @Transactional(readOnly = true)
  public List<StockMovementResponse> getProductStockHistory(Long productId) {

    if (productId == null || productId <= 0) {
      throw new IllegalArgumentException("Product ID must be positive");
    }

    if (!productRepository.existsById(productId)) {
      throw new EntityNotFoundException("Product not found: " + productId);
    }

    return stockMovementRepository.findByProductIdOrderByCreatedAtDesc(productId).stream()
        .map(this::mapToResponse)
        .toList();
  }

  private void validateRequest(StockMovementRequest request) {

    if (request == null) {
      throw new IllegalArgumentException("Stock movement request cannot be null");
    }

    if (request.productId() == null || request.productId() <= 0) {
      throw new IllegalArgumentException("Product ID must be positive");
    }

    if (request.movementType() == null) {
      throw new IllegalArgumentException("Movement type is required");
    }

    if (request.quantity() == null || request.quantity() < 0) {
      throw new IllegalArgumentException("Quantity cannot be negative");
    }
  }

  private void requirePositiveQuantity(int quantity) {

    if (quantity <= 0) {
      throw new IllegalArgumentException(
          "Stock-in and stock-out quantities must be greater than zero");
    }
  }

  private String normalizeNote(String note) {

    if (note == null || note.isBlank()) {
      return null;
    }

    return note.trim();
  }

  private StockMovementResponse mapToResponse(StockMovement movement) {

    Product product = movement.getProduct();

    return new StockMovementResponse(
        movement.getId(),
        product.getId(),
        product.getName(),
        product.getSku(),
        movement.getMovementType(),
        movement.getQuantity(),
        movement.getPreviousQuantity(),
        movement.getNewQuantity(),
        movement.getNote(),
        movement.getCreatedAt());
  }
}
