package com.smartfurniture.backend.service;

import com.smartfurniture.backend.entity.CatalogItem;
import com.smartfurniture.backend.entity.Product;
import com.smartfurniture.backend.entity.CatalogItem.Kind;
import com.smartfurniture.backend.repository.CatalogRepository;
import com.smartfurniture.backend.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional
@RequiredArgsConstructor
public class CatalogService implements ApplicationRunner {
    private final CatalogRepository catalog;
    private final ProductRepository products;

    @Override
    public void run(ApplicationArguments args) {
        products.categories().forEach(name -> importName(Kind.CATEGORY, name));
        products.rooms().forEach(name -> importName(Kind.ROOM, name));
    }

    private void importName(Kind kind, String name) {
        if (catalog.findByKindAndName(kind, name).isEmpty()) {
            catalog.save(new CatalogItem(kind, name));
        }
    }

    public CatalogItem requireSelection(Kind kind, String name) {
        return catalog.findByKindAndName(kind, name.strip())
                .filter(item -> item.getName().equals(name.strip()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Vui lòng chọn loại sản phẩm và không gian trong danh mục."));
    }

    public record Item(long id, Kind kind, String code, String name) {
        static Item from(CatalogItem item) {
            String prefix = item.getKind() == Kind.CATEGORY ? "LSP" : "KG";
            return new Item(item.getId(), item.getKind(), prefix + item.getId(), item.getName());
        }
    }

    @Transactional(readOnly = true)
    public List<Item> list() {
        return catalog.findAllByOrderByNameAsc().stream().map(Item::from).toList();
    }

    public Item create(Kind kind, String name) {
        return Item.from(catalog.saveAndFlush(new CatalogItem(kind, name.strip())));
    }

    private CatalogItem find(Kind kind, long id) {
        return catalog.findByKindAndId(kind, id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Mục này không còn tồn tại."));
    }

    public Item update(Kind kind, long id, String name) {
        CatalogItem item = find(kind, id);
        String previous = item.getName();
        if (kind == Kind.CATEGORY && Product.isLamp(previous) != Product.isLamp(name)
                && products.existsByCategory(previous)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Không thể đổi giữa nhóm đèn và nhóm khác khi loại này đang có sản phẩm.");
        }
        item.rename(name.strip());
        catalog.flush();
        if (kind == Kind.CATEGORY) products.renameCategory(previous, item.getName());
        else products.renameRoom(previous, item.getName());
        return Item.from(item);
    }

    public Item delete(Kind kind, long id) {
        CatalogItem item = find(kind, id);
        if (kind == Kind.CATEGORY ? products.existsByCategory(item.getName()) : products.existsByRoomOrRooms_Id(item.getName(), id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Hãy chuyển các sản phẩm đang dùng mục này sang mục khác trước khi xóa.");
        }
        catalog.delete(item);
        return Item.from(item);
    }
}
