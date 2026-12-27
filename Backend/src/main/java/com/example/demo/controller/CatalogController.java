package com.example.demo.controller;

import com.example.demo.dto.CatalogDtos.CategoryResponse;
import com.example.demo.dto.CatalogDtos.ProductResponse;
import com.example.demo.dto.CatalogDtos.ProductSearchCriteria;
import com.example.demo.dto.CommonDtos.PageResponse;
import com.example.demo.service.CategoryService;
import com.example.demo.service.ProductService;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class CatalogController {

    private final CategoryService categoryService;
    private final ProductService productService;

    public CatalogController(CategoryService categoryService, ProductService productService) {
        this.categoryService = categoryService;
        this.productService = productService;
    }

    @GetMapping("/categories")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'SELLER')")
    public List<CategoryResponse> getActiveCategories() {
        return categoryService.getActiveCategories();
    }

    @GetMapping("/categories/{categoryId}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'SELLER')")
    public CategoryResponse getActiveCategory(@PathVariable Long categoryId) {
        return categoryService.getActiveCategory(categoryId);
    }

    @GetMapping("/products")
    @PreAuthorize("hasRole('CUSTOMER')")
    public PageResponse<ProductResponse> getActiveProducts(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) Long sellerId,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return PageResponse.from(productService.getActiveProducts(
                new ProductSearchCriteria(name, categoryId, minPrice, maxPrice, sellerId), pageable));
    }

    @GetMapping("/products/{productId}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ProductResponse getActiveProduct(@PathVariable Long productId) {
        return productService.getActiveProduct(productId);
    }
}
