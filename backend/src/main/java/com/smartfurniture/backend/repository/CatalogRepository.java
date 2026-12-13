package com.smartfurniture.backend.repository;

import com.smartfurniture.backend.entity.CatalogItem;
import com.smartfurniture.backend.entity.CatalogItem.Kind;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;


import java.util.List;
import java.util.Optional;

public interface CatalogRepository extends JpaRepository<CatalogItem, Long> {
    List<CatalogItem> findAllByOrderByNameAsc();

    @Query(value = "select * from catalog_items where kind = :#{#kind.name()} and name = :name lock in share mode", nativeQuery = true)
    Optional<CatalogItem> findByKindAndName(Kind kind, String name);

    @Query(value = "select * from catalog_items where kind = :#{#kind.name()} and id = :id for update", nativeQuery = true)
    Optional<CatalogItem> findByKindAndId(Kind kind, long id);
}
