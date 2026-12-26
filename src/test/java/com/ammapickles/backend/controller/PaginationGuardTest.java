package com.ammapickles.backend.controller;

import com.ammapickles.backend.repository.CategoryRepository;
import com.ammapickles.backend.repository.OrderRepository;
import com.ammapickles.backend.repository.UserRepository;
import com.ammapickles.backend.service.CategoryService;
import com.ammapickles.backend.service.OrderService;
import com.ammapickles.backend.service.ProductService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.ui.ConcurrentModel;
import org.springframework.ui.Model;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaginationGuardTest {

    @Mock private ProductService productService;
    @Mock private CategoryRepository categoryRepository;
    @Mock private OrderService orderService;
    @Mock private OrderRepository orderRepository;
    @Mock private UserRepository userRepository;
    @Mock private CategoryService categoryService;

    @Test
    void homePageHandlesZeroOrNegativeSizeWithoutCrash() {
        HomeViewController controller = new HomeViewController(productService, categoryRepository);
        when(categoryRepository.findAll()).thenReturn(List.of());
        when(productService.getAllProductsGrouped()).thenReturn(List.of());

        Model model = new ConcurrentModel();
        assertEquals("home", controller.homePage(model, null, null, null, -5, -1));
        assertEquals("home", controller.homePage(model, null, null, null, 0, 0));
    }

    @Test
    void adminOrdersHandlesInvalidStatusAndNegativePage() {
        AdminViewController controller = new AdminViewController(
                orderService, orderRepository, userRepository, productService, categoryService);
        when(orderService.getAllOrders(any(Pageable.class))).thenReturn(Page.empty());

        Model model = new ConcurrentModel();
        String view = controller.ordersList(-2, 500, "NOT_A_STATUS", model);

        assertEquals("admin/orders", view);
        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(orderService).getAllOrders(captor.capture());
        assertEquals(0, captor.getValue().getPageNumber());
        assertEquals(50, captor.getValue().getPageSize());
    }

    @Test
    void productControllerClampsPageSizeAndIgnoresUnknownSortField() {
        ProductController controller = new ProductController(productService);
        when(productService.getAllProducts(any(Pageable.class))).thenReturn(Page.empty());

        controller.getAllProducts(-1, 999, new String[]{"unknownField", "desc"});

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(productService).getAllProducts(captor.capture());
        assertEquals(0, captor.getValue().getPageNumber());
        assertEquals(50, captor.getValue().getPageSize());
        assertEquals("id: ASC", captor.getValue().getSort().toString());
    }
}
