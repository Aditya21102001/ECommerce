package com.example.demo.service;

import com.example.demo.exception.ApiException;
import com.example.demo.dto.CatalogDtos.CategoryRequest;
import com.example.demo.dto.CatalogDtos.CategoryResponse;
import com.example.demo.entity.Category;
import com.example.demo.repo.CategoryRepository;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @Transactional(readOnly = true)
    public Page<CategoryResponse> getAllCategories(Pageable pageable) {
        return categoryRepository.findAllByOrderByNameAsc(pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> getActiveCategories() {
        return categoryRepository.findAllByActiveTrueOrderByNameAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CategoryResponse getActiveCategory(Long categoryId) {
        Category category = categoryRepository.findById(categoryId)
                .filter(Category::isActive)
                .orElseThrow(() -> ApiException.notFound("Category"));
        return toResponse(category);
    }

    @Transactional
    public CategoryResponse createCategory(CategoryRequest request) {
        String name = request.name().trim();
        String slug = request.slug().trim();
        ensureUnique(name, slug, null);

        Category category = new Category();
        applyRequest(category, request, name, slug, resolveParent(request.parentCategoryId()));
        category.setActive(true);
        return toResponse(categoryRepository.save(category));
    }

    @Transactional
    public CategoryResponse updateCategory(Long categoryId, CategoryRequest request) {
        Category category = requireCategory(categoryId);
        String name = request.name().trim();
        String slug = request.slug().trim();
        ensureUnique(name, slug, categoryId);

        Category parent = resolveParent(request.parentCategoryId());
        ensureNoHierarchyCycle(category, parent);
        applyRequest(category, request, name, slug, parent);
        return toResponse(categoryRepository.save(category));
    }

    @Transactional
    public CategoryResponse setCategoryActive(Long categoryId, boolean active) {
        Category category = requireCategory(categoryId);
        category.setActive(active);
        return toResponse(categoryRepository.save(category));
    }

    @Transactional
    public void deleteCategory(Long categoryId) {
        Category category = requireCategory(categoryId);
        if (categoryRepository.hasProducts(categoryId)
                || categoryRepository.existsByParentCategory_Id(categoryId)) {
            throw ApiException.conflict("Category cannot be deleted while products or subcategories depend on it");
        }
        categoryRepository.delete(category);
    }

    @Transactional(readOnly = true)
    public Category requireActiveCategory(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .filter(Category::isActive)
                .orElseThrow(() -> ApiException.notFound("Active category"));
    }

    private Category requireCategory(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> ApiException.notFound("Category"));
    }

    private void ensureUnique(String name, String slug, Long categoryId) {
        boolean duplicateName = categoryId == null
                ? categoryRepository.existsByNameIgnoreCase(name)
                : categoryRepository.existsByNameIgnoreCaseAndIdNot(name, categoryId);
        boolean duplicateSlug = categoryId == null
                ? categoryRepository.existsBySlug(slug)
                : categoryRepository.existsBySlugAndIdNot(slug, categoryId);
        if (duplicateName || duplicateSlug) {
            throw ApiException.conflict("A category with the same name or slug already exists");
        }
    }

    private Category resolveParent(Long parentCategoryId) {
        if (parentCategoryId == null) {
            return null;
        }
        return requireCategory(parentCategoryId);
    }

    private void ensureNoHierarchyCycle(Category category, Category parent) {
        Category ancestor = parent;
        while (ancestor != null) {
            if (ancestor.getId().equals(category.getId())) {
                throw ApiException.badRequest("A category cannot be its own parent or a descendant of itself");
            }
            ancestor = ancestor.getParentCategory();
        }
    }

    private void applyRequest(
            Category category, CategoryRequest request, String name, String slug, Category parent) {
        category.setName(name);
        category.setSlug(slug);
        category.setDescription(trimToNull(request.description()));
        category.setParentCategory(parent);
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private CategoryResponse toResponse(Category category) {
        Category parent = category.getParentCategory();
        return new CategoryResponse(
                category.getId(),
                category.getName(),
                category.getSlug(),
                category.getDescription(),
                category.isActive(),
                parent == null ? null : parent.getId(),
                parent == null ? null : parent.getName(),
                category.getCreatedAt(),
                category.getUpdatedAt());
    }
}
