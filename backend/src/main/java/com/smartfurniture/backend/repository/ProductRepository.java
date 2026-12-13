package com.smartfurniture.backend.repository;

import com.smartfurniture.backend.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {
    @Query(value = "select * from products where code = ?1 for update", nativeQuery = true)
    Optional<Product> findLockedByCode(String code);
    List<Product> findByStatusOrderByIdDesc(Product.Status status);
    boolean existsByCode(String code);
    Optional<Product> findByCodeAndStatus(String code, Product.Status status);
    boolean existsByCategory(String category);
    boolean existsByRoomOrRooms_Id(String room, Long roomId);

    @Query("select distinct p.category from Product p")
    List<String> categories();

    @Query("select distinct p.room from Product p")
    List<String> rooms();

    @Modifying
    @Query("update Product p set p.category = :nextName where p.category = :previous")
    void renameCategory(String previous, String nextName);

    @Modifying
    @Query("update Product p set p.room = :nextName where p.room = :previous")
    void renameRoom(String previous, String nextName);
}
