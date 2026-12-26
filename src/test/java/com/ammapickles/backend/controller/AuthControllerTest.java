package com.ammapickles.backend.controller;

import com.ammapickles.backend.dto.auth.AuthResponse;
import com.ammapickles.backend.dto.auth.RegisterRequest;
import com.ammapickles.backend.dto.common.ApiResponse;
import com.ammapickles.backend.repository.UserRepository;
import com.ammapickles.backend.service.AuthService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthService authService;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AuthController authController;

    @Test
    void apiRegisterIsDisabledAndReturnsForbidden() {
        RegisterRequest req = new RegisterRequest();
        req.setUsername("test");
        req.setEmail("test@example.com");
        req.setPassword("Password@1");

        ResponseEntity<ApiResponse<AuthResponse>> response = authController.register(req);

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertNotNull(response.getBody());
        assertFalse(response.getBody().isSuccess());
        verifyNoInteractions(authService);
    }

    @Test
    void checkPhoneReturnsTrueWhenAvailableAndFalseWhenTaken() {
        when(userRepository.existsByPhoneNumber("9876543210")).thenReturn(false);
        when(userRepository.existsByPhoneNumber("9123456789")).thenReturn(true);

        ResponseEntity<ApiResponse<Boolean>> availableRes = authController.checkPhone("9876543210");
        ResponseEntity<ApiResponse<Boolean>> takenRes = authController.checkPhone("9123456789");

        assertEquals(HttpStatus.OK, availableRes.getStatusCode());
        assertNotNull(availableRes.getBody());
        assertTrue(availableRes.getBody().getData());

        assertEquals(HttpStatus.OK, takenRes.getStatusCode());
        assertNotNull(takenRes.getBody());
        assertFalse(takenRes.getBody().getData());
        assertEquals("This number is already used by an account. Leave this blank or log in",
                takenRes.getBody().getMessage());
    }

    @Test
    void checkEmailTrimsAndLowercasesEmail() {
        when(userRepository.existsByEmail("user@example.com")).thenReturn(true);

        ResponseEntity<ApiResponse<Boolean>> res = authController.checkEmail("  USER@Example.COM ");

        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertNotNull(res.getBody());
        assertFalse(res.getBody().getData());
    }
}
