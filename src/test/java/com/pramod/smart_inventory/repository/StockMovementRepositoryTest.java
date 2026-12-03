package com.pramod.smart_inventory.repository;

import static org.junit.jupiter.api.Assertions.*;

import com.pramod.smart_inventory.entity.MovementType;
import com.pramod.smart_inventory.entity.Product;
import com.pramod.smart_inventory.entity.StockMovement;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

@DataJpaTest
class StockMovementRepositoryTest {

  @Autowired private StockMovementRepository stockMovementRepository;

  @Autowired private ProductRepository productRepository;

  private Product product;

  @BeforeEach
  void setUp() {

    stockMovementRepository.deleteAll();
    productRepository.deleteAll();

    product = new Product();
    product.setSku("LAP-001");
    product.setName("Laptop");
    product.setDescription("Test laptop");
    product.setPrice(new BigDecimal("50000.00"));
    product.setQuantity(70);
    product.setMinimumStockLevel(5);
    product.setActive(true);

    product = productRepository.saveAndFlush(product);
  }

  private StockMovement createMovement(MovementType type, int quantity, int previous, int current) {

    StockMovement movement = new StockMovement();

    movement.setProduct(product);
    movement.setMovementType(type);
    movement.setQuantity(quantity);
    movement.setPreviousQuantity(previous);
    movement.setNewQuantity(current);
    movement.setNote("Repository test");

    return movement;
  }

  @Test
  void shouldSaveStockMovement() {

    StockMovement movement = createMovement(MovementType.STOCK_IN, 20, 50, 70);

    StockMovement saved = stockMovementRepository.saveAndFlush(movement);

    assertNotNull(saved.getId());
    assertEquals(20, saved.getQuantity());
    assertEquals(50, saved.getPreviousQuantity());
    assertEquals(70, saved.getNewQuantity());
    assertEquals(MovementType.STOCK_IN, saved.getMovementType());
  }

  @Test
  void shouldFindMovementByProductId() {

    stockMovementRepository.saveAndFlush(createMovement(MovementType.STOCK_IN, 20, 50, 70));

    List<StockMovement> movements =
        stockMovementRepository.findByProductIdOrderByCreatedAtDesc(product.getId());

    assertEquals(1, movements.size());
    assertEquals(product.getId(), movements.get(0).getProduct().getId());
  }

  @Test
  void shouldFindMovementByMovementType() {

    stockMovementRepository.saveAndFlush(createMovement(MovementType.STOCK_IN, 20, 50, 70));

    stockMovementRepository.saveAndFlush(createMovement(MovementType.STOCK_OUT, 10, 70, 60));

    List<StockMovement> movements =
        stockMovementRepository.findByMovementType(MovementType.STOCK_IN);

    assertEquals(1, movements.size());
    assertEquals(MovementType.STOCK_IN, movements.get(0).getMovementType());
  }

  @Test
  void shouldCountSavedMovements() {

    stockMovementRepository.saveAndFlush(createMovement(MovementType.STOCK_IN, 20, 50, 70));

    stockMovementRepository.saveAndFlush(createMovement(MovementType.STOCK_OUT, 10, 70, 60));

    assertEquals(2, stockMovementRepository.count());
  }

  @Test
  void shouldDeleteMovement() {

    StockMovement saved =
        stockMovementRepository.saveAndFlush(createMovement(MovementType.STOCK_IN, 20, 50, 70));

    Long movementId = saved.getId();

    stockMovementRepository.delete(saved);
    stockMovementRepository.flush();

    assertFalse(stockMovementRepository.existsById(movementId));
  }
}
