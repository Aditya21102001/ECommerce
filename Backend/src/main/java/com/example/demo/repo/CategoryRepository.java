package com.example.demo.repo;

import com.example.demo.entity.Category;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    boolean existsBySlug(String slug);

    boolean existsBySlugAndIdNot(String slug, Long id);

    @Query("""
            select case when count(product) > 0 then true else false end
            from Product product join product.category category
            where category.id = :categoryId
            """)
    boolean hasProducts(@Param("categoryId") Long categoryId);

    boolean existsByParentCategory_Id(Long parentCategoryId);

    List<Category> findAllByActiveTrueOrderByNameAsc();

    Page<Category> findAllByOrderByNameAsc(Pageable pageable);
}
