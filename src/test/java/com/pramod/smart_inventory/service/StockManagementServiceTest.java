package com.pramod.smart_inventory.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.pramod.smart_inventory.dto.StockMovementRequest;
import com.pramod.smart_inventory.dto.StockMovementResponse;
import com.pramod.smart_inventory.entity.MovementType;
import com.pramod.smart_inventory.entity.Product;
import com.pramod.smart_inventory.entity.StockMovement;
import com.pramod.smart_inventory.repository.ProductRepository;
import com.pramod.smart_inventory.repository.StockMovementRepository;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class StockManagementServiceTest {

  @Mock private ProductRepository productRepository;

  @Mock private StockMovementRepository stockMovementRepository;

  @InjectMocks private StockManagementService stockManagementService;

  private Product product;

  @BeforeEach
  void setUp() {

    product = new Product();
    product.setName("Laptop");
    product.setSku("LAP-001");
    product.setQuantity(50);
    product.setMinimumStockLevel(5);
    product.setPrice(new BigDecimal("50000.00"));
    product.setActive(true);
  }

  @Test
  void stockInShouldIncreaseProductQuantity() {

    when(productRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(product));

    when(stockMovementRepository.save(any(StockMovement.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    StockMovementRequest request =
        new StockMovementRequest(1L, MovementType.STOCK_IN, 20, "New supplier delivery");

    StockMovementResponse response = stockManagementService.processStockMovement(request);

    assertEquals(70, product.getQuantity());
    assertEquals(50, response.previousQuantity());
    assertEquals(70, response.newQuantity());
    assertEquals(20, response.quantity());
    assertEquals(MovementType.STOCK_IN, response.movementType());

    verify(productRepository).save(product);
    verify(stockMovementRepository).save(any(StockMovement.class));
  }

  @Test
  void stockOutShouldDecreaseProductQuantity() {

    when(productRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(product));

    when(stockMovementRepository.save(any(StockMovement.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    StockMovementRequest request =
        new StockMovementRequest(1L, MovementType.STOCK_OUT, 10, "Customer order");

    StockMovementResponse response = stockManagementService.processStockMovement(request);

    assertEquals(40, product.getQuantity());
    assertEquals(50, response.previousQuantity());
    assertEquals(40, response.newQuantity());
    assertEquals(10, response.quantity());

    verify(productRepository).save(product);
    verify(stockMovementRepository).save(any(StockMovement.class));
  }

  @Test
  void stockOutShouldRejectInsufficientStock() {

    when(productRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(product));

    StockMovementRequest request =
        new StockMovementRequest(1L, MovementType.STOCK_OUT, 60, "Excess order");

    assertThrows(
        IllegalArgumentException.class, () -> stockManagementService.processStockMovement(request));

    assertEquals(50, product.getQuantity());

    verify(productRepository, never()).save(any(Product.class));
    verify(stockMovementRepository, never()).save(any(StockMovement.class));
  }

  @Test
  void adjustmentShouldUpdateProductQuantity() {

    when(productRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(product));

    when(stockMovementRepository.save(any(StockMovement.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    StockMovementRequest request =
        new StockMovementRequest(1L, MovementType.ADJUSTMENT, 35, "Physical inventory correction");

    StockMovementResponse response = stockManagementService.processStockMovement(request);

    assertEquals(35, product.getQuantity());
    assertEquals(50, response.previousQuantity());
    assertEquals(35, response.newQuantity());
    assertEquals(15, response.quantity());
    assertEquals(MovementType.ADJUSTMENT, response.movementType());

    verify(productRepository).save(product);
    verify(stockMovementRepository).save(any(StockMovement.class));
  }

  @Test
  void adjustmentShouldAllowZeroStock() {

    when(productRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(product));

    when(stockMovementRepository.save(any(StockMovement.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    StockMovementRequest request =
        new StockMovementRequest(1L, MovementType.ADJUSTMENT, 0, "Inventory is empty");

    StockMovementResponse response = stockManagementService.processStockMovement(request);

    assertEquals(0, product.getQuantity());
    assertEquals(50, response.previousQuantity());
    assertEquals(0, response.newQuantity());
    assertEquals(50, response.quantity());

    verify(productRepository).save(product);
    verify(stockMovementRepository).save(any(StockMovement.class));
  }

  @Test
  void stockInShouldRejectZeroQuantity() {

    when(productRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(product));

    StockMovementRequest request =
        new StockMovementRequest(1L, MovementType.STOCK_IN, 0, "Invalid stock");

    assertThrows(
        IllegalArgumentException.class, () -> stockManagementService.processStockMovement(request));

    assertEquals(50, product.getQuantity());

    verify(productRepository, never()).save(any(Product.class));
    verify(stockMovementRepository, never()).save(any(StockMovement.class));
  }

  @Test
  void stockOutShouldRejectZeroQuantity() {

    when(productRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(product));

    StockMovementRequest request =
        new StockMovementRequest(1L, MovementType.STOCK_OUT, 0, "Invalid stock");

    assertThrows(
        IllegalArgumentException.class, () -> stockManagementService.processStockMovement(request));

    assertEquals(50, product.getQuantity());

    verify(productRepository, never()).save(any(Product.class));
    verify(stockMovementRepository, never()).save(any(StockMovement.class));
  }

  @Test
  void shouldThrowExceptionWhenProductDoesNotExist() {

    when(productRepository.findByIdForUpdate(99L)).thenReturn(Optional.empty());

    StockMovementRequest request =
        new StockMovementRequest(99L, MovementType.STOCK_IN, 10, "New stock");

    assertThrows(
        jakarta.persistence.EntityNotFoundException.class,
        () -> stockManagementService.processStockMovement(request));

    verify(productRepository, never()).save(any(Product.class));
    verify(stockMovementRepository, never()).save(any(StockMovement.class));
  }

  @Test
  void shouldRejectNullRequest() {

    assertThrows(
        IllegalArgumentException.class, () -> stockManagementService.processStockMovement(null));

    verifyNoInteractions(productRepository);
    verifyNoInteractions(stockMovementRepository);
  }

  @Test
  void adjustmentShouldRejectUnchangedQuantity() {

    when(productRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(product));

    StockMovementRequest request =
        new StockMovementRequest(1L, MovementType.ADJUSTMENT, 50, "No change");

    assertThrows(
        IllegalArgumentException.class, () -> stockManagementService.processStockMovement(request));

    assertEquals(50, product.getQuantity());

    verify(productRepository, never()).save(any(Product.class));
    verify(stockMovementRepository, never()).save(any(StockMovement.class));
  }
}
