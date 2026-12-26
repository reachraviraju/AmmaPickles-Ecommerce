package com.ammapickles.backend.controller;

import com.ammapickles.backend.entity.User;
import com.ammapickles.backend.repository.CustomOrderRequestRepository;
import com.ammapickles.backend.security.CustomUserDetails;
import com.ammapickles.backend.service.AddressService;
import com.ammapickles.backend.service.OrderService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ui.ConcurrentModel;
import org.springframework.ui.Model;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderViewControllerTest {

    @Mock
    private OrderService orderService;

    @Mock
    private AddressService addressService;

    @Mock
    private CustomOrderRequestRepository customOrderRepo;

    @InjectMocks
    private OrderViewController controller;

    @Test
    void ordersPageQueriesCustomOrdersByUserIdOnly() {
        User user = User.builder()
                .id(15L)
                .username("ravi")
                .email("ravi@example.com")
                .phoneNumber("9999999999")
                .build();
        CustomUserDetails details = new CustomUserDetails(user);

        when(orderService.getOrdersByUser(15L)).thenReturn(List.of());
        when(customOrderRepo.findConfirmedByUserId(15L)).thenReturn(List.of());

        Model model = new ConcurrentModel();
        String view = controller.ordersPage(details, model);

        assertEquals("orders", view);
        verify(customOrderRepo).findConfirmedByUserId(15L);
    }
}
