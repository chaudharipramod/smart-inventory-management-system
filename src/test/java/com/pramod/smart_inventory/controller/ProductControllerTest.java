package com.pramod.smart_inventory.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.pramod.smart_inventory.entity.Product;
import com.pramod.smart_inventory.exception.GlobalExceptionHandler;
import com.pramod.smart_inventory.service.ProductService;
import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

@ExtendWith(MockitoExtension.class)
class ProductControllerTest {

  @Mock private ProductService productService;

  @InjectMocks private ProductController productController;

  private MockMvc mockMvc;

  private Product product;

  private static final String BASE_URL = "/api/v1/products";

  @BeforeEach
  void setUp() {
    LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();

    validator.afterPropertiesSet();

    mockMvc =
        MockMvcBuilders.standaloneSetup(productController)
            .setControllerAdvice(new GlobalExceptionHandler())
            .setValidator(validator)
            .build();

    product = new Product();
    product.setId(1L);
    product.setSku("LAPTOP-001");
    product.setName("Dell Laptop");
    product.setDescription("Business laptop");
    product.setPrice(new BigDecimal("55000.00"));
    product.setQuantity(25);
    product.setMinimumStockLevel(5);
    product.setActive(true);
    product.setCreatedAt(LocalDateTime.now());
    product.setUpdatedAt(LocalDateTime.now());
  }

  private String validProductJson() {
    return """
                {
                    "sku": "LAPTOP-001",
                    "name": "Dell Laptop",
                    "description": "Business laptop",
                    "price": 55000.00,
                    "quantity": 25,
                    "minimumStockLevel": 5,
                    "active": true
                }
                """;
  }

  @Test
  void createProductSuccessfully() throws Exception {
    when(productService.createProduct(any(Product.class))).thenReturn(product);

    mockMvc
        .perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON).content(validProductJson()))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(1))
        .andExpect(jsonPath("$.sku").value("LAPTOP-001"))
        .andExpect(jsonPath("$.name").value("Dell Laptop"))
        .andExpect(jsonPath("$.price").value(55000.00))
        .andExpect(jsonPath("$.quantity").value(25));

    verify(productService).createProduct(any(Product.class));
  }

  @Test
  void createProductWithInvalidPriceReturnsBadRequest() throws Exception {

    String json =
        """
                {
                    "sku": "TEST-001",
                    "name": "Test Product",
                    "description": "Testing",
                    "price": -100,
                    "quantity": 10,
                    "minimumStockLevel": 2,
                    "active": true
                }
                """;

    mockMvc
        .perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON).content(json))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.message").value("price: Price must be greater than zero"));

    verifyNoInteractions(productService);
  }

  @Test
  void createProductWithMissingSkuReturnsBadRequest() throws Exception {

    String json =
        """
                {
                    "name": "Test Product",
                    "description": "Testing",
                    "price": 100,
                    "quantity": 10,
                    "minimumStockLevel": 2,
                    "active": true
                }
                """;

    mockMvc
        .perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON).content(json))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.message").value("sku: SKU is required"));

    verifyNoInteractions(productService);
  }

  @Test
  void getProductByIdSuccessfully() throws Exception {
    when(productService.getProductById(1L)).thenReturn(product);

    mockMvc
        .perform(get(BASE_URL + "/1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(1))
        .andExpect(jsonPath("$.sku").value("LAPTOP-001"))
        .andExpect(jsonPath("$.name").value("Dell Laptop"));

    verify(productService).getProductById(1L);
  }

  @Test
  void getProductByIdWhenNotFoundReturns404() throws Exception {

    when(productService.getProductById(99L))
        .thenThrow(new EntityNotFoundException("Product not found: 99"));

    mockMvc
        .perform(get(BASE_URL + "/99"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.status").value(404))
        .andExpect(jsonPath("$.message").value("Product not found: 99"));
  }

  @Test
  void getAllProductsSuccessfully() throws Exception {
    Page<Product> page = new PageImpl<>(List.of(product), PageRequest.of(0, 10), 1);

    when(productService.getAllProducts(any())).thenReturn(page);

    mockMvc
        .perform(get(BASE_URL).param("page", "0").param("size", "10"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalElements").value(1))
        .andExpect(jsonPath("$.content[0].id").value(1))
        .andExpect(jsonPath("$.content[0].sku").value("LAPTOP-001"));
  }

  @Test
  void getAllProductsWithInvalidPageSizeReturns400() throws Exception {

    mockMvc
        .perform(get(BASE_URL).param("page", "0").param("size", "0"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(
            jsonPath("$.message")
                .value("Page must be non-negative and size must be between 1 and 100"));

    verifyNoInteractions(productService);
  }

  @Test
  void updateProductSuccessfully() throws Exception {
    Product updated = new Product();
    updated.setId(1L);
    updated.setSku("LAPTOP-001");
    updated.setName("Updated Dell Laptop");
    updated.setDescription("Updated laptop");
    updated.setPrice(new BigDecimal("52000.00"));
    updated.setQuantity(40);
    updated.setMinimumStockLevel(10);
    updated.setActive(true);
    updated.setCreatedAt(product.getCreatedAt());
    updated.setUpdatedAt(LocalDateTime.now());

    String json =
        """
                {
                    "sku": "LAPTOP-001",
                    "name": "Updated Dell Laptop",
                    "description": "Updated laptop",
                    "price": 52000.00,
                    "quantity": 40,
                    "minimumStockLevel": 10,
                    "active": true
                }
                """;

    when(productService.updateProduct(eq(1L), any(Product.class))).thenReturn(updated);

    mockMvc
        .perform(put(BASE_URL + "/1").contentType(MediaType.APPLICATION_JSON).content(json))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(1))
        .andExpect(jsonPath("$.name").value("Updated Dell Laptop"))
        .andExpect(jsonPath("$.price").value(52000.00))
        .andExpect(jsonPath("$.quantity").value(40));

    verify(productService).updateProduct(eq(1L), any(Product.class));
  }

  @Test
  void deleteProductSuccessfully() throws Exception {
    doNothing().when(productService).deleteProduct(1L);

    mockMvc.perform(delete(BASE_URL + "/1")).andExpect(status().isNoContent());

    verify(productService).deleteProduct(1L);
  }

  @Test
  void deleteProductWhenNotFoundReturns404() throws Exception {

    doThrow(new EntityNotFoundException("Product not found: 99"))
        .when(productService)
        .deleteProduct(99L);

    mockMvc
        .perform(delete(BASE_URL + "/99"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.status").value(404))
        .andExpect(jsonPath("$.message").value("Product not found: 99"));
  }
}
