package com.smartfurniture.backend.order;

import com.smartfurniture.backend.entity.*;
import com.smartfurniture.backend.exception.AuthException;
import com.smartfurniture.backend.promotion.PromotionService;
import com.smartfurniture.backend.repository.ProductRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrderControllerTest {
    private final Product product = mock(Product.class);
    private final ProductRepository products = mock(ProductRepository.class);
    private final PromotionService promotions = mock(PromotionService.class);
    private final EntityManager db = mock(EntityManager.class);
    private final OrderController controller = new OrderController(db, products, promotions);

    OrderControllerTest() {
        when(products.findLockedByCode("A")).thenReturn(Optional.of(product));
        when(product.getCode()).thenReturn("A");
        when(product.getStatus()).thenReturn(Product.Status.ACTIVE);
        when(product.getPrice()).thenReturn(BigDecimal.valueOf(100000));
        when(product.getQuantity()).thenReturn(2);
        when(product.roomNames()).thenReturn(List.of("Phòng khách"));
        when(promotions.redeem("SALE", 200000)).thenReturn(15);
    }

    private OrderController.Input input(int units, long total) {
        return new OrderController.Input("A", units, null, null, null, "An", "0900000000",
                "Hà Nội", "SALE", SalesOrder.Method.COD, total);
    }

    @Test void rejectsChangedTotalAndInsufficientInventory() {
        assertThrows(AuthException.class, () -> controller.place(input(2, 1), () -> "buyer"));
        assertThrows(AuthException.class, () -> controller.place(input(3, 300000), () -> "buyer"));
        verify(product, never()).adjustStock(anyInt());
        verifyNoInteractions(db);
    }

    @Test void placesDiscountedCodOrder() {
        doAnswer(call -> {
            SalesOrder order = call.getArgument(0);
            assertEquals(170000L, order.getTotal());
            assertEquals("An", order.getRecipient());
            assertFalse(order.getPaid());
            var id = SalesOrder.class.getDeclaredField("id");
            id.setAccessible(true);
            id.set(order, 5L);
            return null;
        }).when(db).persist(any());
        var receipt = controller.place(input(2, 170000), () -> "buyer");
        assertEquals(5L, receipt.id());
        assertFalse(receipt.paid());
        verify(product).adjustStock(-2);
    }

}
