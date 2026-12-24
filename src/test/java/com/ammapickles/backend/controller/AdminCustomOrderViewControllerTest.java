package com.ammapickles.backend.controller;

import com.ammapickles.backend.entity.CustomOrderRequest;
import com.ammapickles.backend.entity.User;
import com.ammapickles.backend.repository.ChatMessageRepository;
import com.ammapickles.backend.repository.CustomOrderRequestRepository;
import com.ammapickles.backend.repository.UserRepository;
import com.ammapickles.backend.service.CustomPickleChatService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ui.ConcurrentModel;
import org.springframework.ui.Model;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminCustomOrderViewControllerTest {

    @Mock
    private CustomOrderRequestRepository customOrderRepo;

    @Mock
    private ChatMessageRepository chatMessageRepo;

    @Mock
    private CustomPickleChatService chatService;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AdminCustomOrderViewController controller;

    @Test
    void viewCustomOrderFetchesRequestWithUserToAvoidLazyInitError() {
        User user = User.builder().id(7L).username("ravi").build();
        CustomOrderRequest order = CustomOrderRequest.builder()
                .id(42L)
                .sessionId("sess-1")
                .user(user)
                .build();

        when(customOrderRepo.findByIdWithUser(42L)).thenReturn(Optional.of(order));
        when(chatService.getChatHistory("sess-1")).thenReturn(List.of());

        Model model = new ConcurrentModel();
        String view = controller.viewCustomOrder(42L, model);

        assertEquals("admin/custom-order-detail", view);
        assertSame(order, model.getAttribute("request"));
        verify(customOrderRepo).findByIdWithUser(42L);
    }
}
