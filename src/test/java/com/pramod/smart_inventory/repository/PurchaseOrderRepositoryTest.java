package com.pramod.smart_inventory.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.pramod.smart_inventory.entity.PurchaseOrder;
import com.pramod.smart_inventory.entity.PurchaseOrderStatus;
import com.pramod.smart_inventory.entity.Supplier;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

@DataJpaTest
class PurchaseOrderRepositoryTest {

  @Autowired private PurchaseOrderRepository purchaseOrderRepository;

  @Autowired private SupplierRepository supplierRepository;

  private Supplier supplier;
  private PurchaseOrder draftOrder;
  private PurchaseOrder orderedOrder;
  private PurchaseOrder receivedOrder;

  @BeforeEach
  void setUp() {
    purchaseOrderRepository.deleteAll();
    supplierRepository.deleteAll();

    supplier = new Supplier();
    supplier.setName("ABC Suppliers");
    supplier.setContactPerson("John");
    supplier.setEmail("abc@example.com");
    supplier.setPhone("9876543210");
    supplier.setAddress("Mumbai, Maharashtra");
    supplier.setActive(true);

    supplier = supplierRepository.saveAndFlush(supplier);

    draftOrder = createOrder("PO-TEST-001", PurchaseOrderStatus.DRAFT);
    orderedOrder = createOrder("PO-TEST-002", PurchaseOrderStatus.ORDERED);
    receivedOrder = createOrder("PO-TEST-003", PurchaseOrderStatus.RECEIVED);

    purchaseOrderRepository.saveAllAndFlush(List.of(draftOrder, orderedOrder, receivedOrder));
  }

  private PurchaseOrder createOrder(String orderNumber, PurchaseOrderStatus status) {
    PurchaseOrder order = new PurchaseOrder();

    order.setOrderNumber(orderNumber);
    order.setSupplier(supplier);
    order.setStatus(status);
    order.setOrderDate(LocalDate.now());
    order.setExpectedDeliveryDate(LocalDate.now().plusDays(7));
    order.setTotalAmount(new BigDecimal("1500.00"));
    order.setNotes("Repository test order");

    return order;
  }

  @Test
  @DisplayName("Should find purchase order by order number")
  void findByOrderNumberShouldReturnOrder() {
    Optional<PurchaseOrder> result = purchaseOrderRepository.findByOrderNumber("PO-TEST-001");

    assertThat(result).isPresent();
    assertThat(result.get().getOrderNumber()).isEqualTo("PO-TEST-001");
    assertThat(result.get().getStatus()).isEqualTo(PurchaseOrderStatus.DRAFT);
  }

  @Test
  @DisplayName("Should return empty when order number does not exist")
  void findByOrderNumberShouldReturnEmpty() {
    Optional<PurchaseOrder> result = purchaseOrderRepository.findByOrderNumber("PO-UNKNOWN");

    assertThat(result).isEmpty();
  }

  @Test
  @DisplayName("Should return true when order number exists")
  void existsByOrderNumberShouldReturnTrue() {
    assertThat(purchaseOrderRepository.existsByOrderNumber("PO-TEST-001")).isTrue();
  }

  @Test
  @DisplayName("Should return false when order number does not exist")
  void existsByOrderNumberShouldReturnFalse() {
    assertThat(purchaseOrderRepository.existsByOrderNumber("PO-UNKNOWN")).isFalse();
  }

  @Test
  @DisplayName("Should find purchase orders by status")
  void findByStatusShouldReturnMatchingOrders() {
    Page<PurchaseOrder> result =
        purchaseOrderRepository.findByStatus(PurchaseOrderStatus.DRAFT, PageRequest.of(0, 10));

    assertThat(result.getContent()).hasSize(1);
    assertThat(result.getContent().get(0).getOrderNumber()).isEqualTo("PO-TEST-001");
  }

  @Test
  @DisplayName("Should return empty page when status has no matching orders")
  void findByStatusShouldReturnEmptyPage() {
    Page<PurchaseOrder> result =
        purchaseOrderRepository.findByStatus(PurchaseOrderStatus.CANCELLED, PageRequest.of(0, 10));

    assertThat(result.getContent()).isEmpty();
    assertThat(result.getTotalElements()).isZero();
  }

  @Test
  @DisplayName("Should find purchase orders by supplier ID")
  void findBySupplierIdShouldReturnMatchingOrders() {
    Page<PurchaseOrder> result =
        purchaseOrderRepository.findBySupplierId(supplier.getId(), PageRequest.of(0, 10));

    assertThat(result.getContent()).hasSize(3);
    assertThat(result.getContent())
        .extracting(PurchaseOrder::getOrderNumber)
        .containsExactlyInAnyOrder("PO-TEST-001", "PO-TEST-002", "PO-TEST-003");
  }

  @Test
  @DisplayName("Should return empty page for supplier without orders")
  void findBySupplierIdShouldReturnEmptyPage() {
    Page<PurchaseOrder> result =
        purchaseOrderRepository.findBySupplierId(999999L, PageRequest.of(0, 10));

    assertThat(result.getContent()).isEmpty();
  }

  @Test
  @DisplayName("Should find purchase orders by supplier and status")
  void findBySupplierIdAndStatusShouldReturnMatchingOrders() {
    Page<PurchaseOrder> result =
        purchaseOrderRepository.findBySupplierIdAndStatus(
            supplier.getId(), PurchaseOrderStatus.ORDERED, PageRequest.of(0, 10));

    assertThat(result.getContent()).hasSize(1);
    assertThat(result.getContent().get(0).getOrderNumber()).isEqualTo("PO-TEST-002");
  }

  @Test
  @DisplayName("Should return empty page when supplier and status do not match")
  void findBySupplierIdAndStatusShouldReturnEmptyPage() {
    Page<PurchaseOrder> result =
        purchaseOrderRepository.findBySupplierIdAndStatus(
            supplier.getId(), PurchaseOrderStatus.CANCELLED, PageRequest.of(0, 10));

    assertThat(result.getContent()).isEmpty();
  }

  @Test
  @DisplayName("Should find purchase order using pessimistic write lock query")
  void findByIdForUpdateShouldReturnOrder() {
    Optional<PurchaseOrder> result = purchaseOrderRepository.findByIdForUpdate(draftOrder.getId());

    assertThat(result).isPresent();
    assertThat(result.get().getOrderNumber()).isEqualTo("PO-TEST-001");
  }

  @Test
  @DisplayName("Should return empty when pessimistic lock query uses unknown ID")
  void findByIdForUpdateShouldReturnEmpty() {
    Optional<PurchaseOrder> result = purchaseOrderRepository.findByIdForUpdate(999999L);

    assertThat(result).isEmpty();
  }
}
