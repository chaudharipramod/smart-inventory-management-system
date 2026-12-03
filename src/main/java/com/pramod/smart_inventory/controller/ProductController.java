package com.pramod.smart_inventory.controller;

import com.pramod.smart_inventory.dto.ProductRequest;
import com.pramod.smart_inventory.dto.ProductResponse;
import com.pramod.smart_inventory.entity.Product;
import com.pramod.smart_inventory.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/products")
public class ProductController {

  private final ProductService productService;

  public ProductController(ProductService productService) {
    this.productService = productService;
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public ProductResponse createProduct(@Valid @RequestBody ProductRequest request) {

    Product product = new Product();
    mapRequestToProduct(request, product);

    return mapToResponse(productService.createProduct(product));
  }

  @GetMapping("/{id}")
  public ProductResponse getProduct(@PathVariable Long id) {
    return mapToResponse(productService.getProductById(id));
  }

  @GetMapping
  public Page<ProductResponse> getAllProducts(
      @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {

    if (page < 0 || size < 1 || size > 100) {
      throw new IllegalArgumentException(
          "Page must be non-negative and size must be between 1 and 100");
    }

    Pageable pageable = PageRequest.of(page, size, Sort.by("id").descending());

    return productService.getAllProducts(pageable).map(this::mapToResponse);
  }

  @PutMapping("/{id}")
  public ProductResponse updateProduct(
      @PathVariable Long id, @Valid @RequestBody ProductRequest request) {

    Product product = new Product();
    mapRequestToProduct(request, product);

    return mapToResponse(productService.updateProduct(id, product));
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deleteProduct(@PathVariable Long id) {
    productService.deleteProduct(id);
  }

  private void mapRequestToProduct(ProductRequest request, Product product) {

    product.setSku(request.sku());
    product.setName(request.name().trim());
    product.setDescription(request.description());
    product.setPrice(request.price());
    product.setQuantity(request.quantity());
    product.setMinimumStockLevel(request.minimumStockLevel());
    product.setActive(request.active() != null ? request.active() : true);
  }

  private ProductResponse mapToResponse(Product product) {
    return new ProductResponse(
        product.getId(),
        product.getSku(),
        product.getName(),
        product.getDescription(),
        product.getPrice(),
        product.getQuantity(),
        product.getMinimumStockLevel(),
        product.getActive(),
        product.getCreatedAt(),
        product.getUpdatedAt());
  }
}
