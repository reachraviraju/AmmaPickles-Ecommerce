package com.ammapickles.backend.service;

import com.ammapickles.backend.dto.product.CategoryRequest;
import com.ammapickles.backend.dto.order.OrderRequest;
import com.ammapickles.backend.service.impl.CategoryServiceImpl;
import com.ammapickles.backend.service.impl.OrderServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.cache.annotation.CacheEvict;

import java.lang.reflect.Method;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ProductCacheEvictionTest {

    @Test
    void orderMutationsEvictProductCaches() throws NoSuchMethodException {
        assertEvictsProductCaches(OrderServiceImpl.class.getMethod("placeOrder", Long.class, OrderRequest.class));
        assertEvictsProductCaches(OrderServiceImpl.class.getMethod("cancelOrder", Long.class, Long.class));
    }

    @Test
    void categoryMutationsEvictProductCaches() throws NoSuchMethodException {
        assertEvictsProductCaches(CategoryServiceImpl.class.getMethod("addCategory", CategoryRequest.class));
        assertEvictsProductCaches(CategoryServiceImpl.class.getMethod("updateCategory", Long.class, CategoryRequest.class));
        assertEvictsProductCaches(CategoryServiceImpl.class.getMethod("deleteCategory", Long.class));
    }

    private void assertEvictsProductCaches(Method method) {
        CacheEvict cacheEvict = method.getAnnotation(CacheEvict.class);
        assertNotNull(cacheEvict, method.getName() + " should declare @CacheEvict");
        assertTrue(cacheEvict.allEntries(), method.getName() + " should set allEntries = true");
        List<String> caches = List.of(cacheEvict.value());
        assertTrue(caches.containsAll(List.of("productsGrouped", "productsByCategory", "product")),
                method.getName() + " should evict productsGrouped, productsByCategory, and product");
    }
}
