package com.zetwerk.stm.repository;

import com.zetwerk.stm.domain.Product;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, UUID> {

    List<Product> findAllByOrderBySkuAsc();

    @Query("""
            SELECT p FROM Product p
            WHERE LOWER(p.sku) LIKE LOWER(CONCAT('%', :q, '%'))
               OR LOWER(p.name) LIKE LOWER(CONCAT('%', :q, '%'))
            ORDER BY p.sku ASC
            """)
    List<Product> searchByQuery(@Param("q") String q);

    boolean existsBySkuIgnoreCase(String sku);

    boolean existsBySkuIgnoreCaseAndIdNot(String sku, UUID id);
}
