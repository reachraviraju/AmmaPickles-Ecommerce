package com.ammapickles.backend.controller;

import com.ammapickles.backend.entity.User;
import com.ammapickles.backend.repository.CustomOrderRequestRepository;
import com.ammapickles.backend.repository.OrderRepository;
import com.ammapickles.backend.repository.UserRepository;
import com.ammapickles.backend.security.CustomUserDetails;
import com.ammapickles.backend.service.AddressService;
import com.ammapickles.backend.service.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import java.lang.reflect.Method;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProfileViewControllerTest {

    @Mock private UserService userService;
    @Mock private AddressService addressService;
    @Mock private OrderRepository orderRepository;
    @Mock private CustomOrderRequestRepository customOrderRequestRepository;
    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;

    @InjectMocks
    private ProfileViewController controller;

    private CustomUserDetails userDetails(Long id) {
        return new CustomUserDetails(User.builder()
                .id(id)
                .username("ravi")
                .email("ravi@example.com")
                .password("encoded-old")
                .build());
    }

    @Test
    void updateProfileIsTransactional() throws Exception {
        Method m = ProfileViewController.class.getMethod("updateProfile",
                CustomUserDetails.class, String.class, String.class,
                String.class, String.class, String.class,
                org.springframework.web.servlet.mvc.support.RedirectAttributes.class);
        assertNotNull(m.getAnnotation(Transactional.class));
    }

    @Test
    void updateProfileRejectsWrongCurrentPasswordWithoutSaving() {
        User user = User.builder().id(1L).password("encoded-old").build();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrongPass", "encoded-old")).thenReturn(false);

        RedirectAttributesModelMap flash = new RedirectAttributesModelMap();
        String view = controller.updateProfile(
                userDetails(1L), "Ravi", null, "wrongPass", "NewPass@123", "NewPass@123", flash);

        assertEquals("redirect:/profile", view);
        assertEquals("Current password is incorrect.", flash.getFlashAttributes().get("errorMsg"));
        verifyNoInteractions(userService);
        verify(userRepository, never()).save(any());
    }

    @Test
    void updateProfileRejectsWeakPasswordNotMatchingRegistrationRules() {
        User user = User.builder().id(1L).password("encoded-old").build();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("oldPass", "encoded-old")).thenReturn(true);

        RedirectAttributesModelMap flash = new RedirectAttributesModelMap();
        String view = controller.updateProfile(
                userDetails(1L), "Ravi", null, "oldPass", "weakpass", "weakpass", flash);

        assertEquals("redirect:/profile", view);
        assertTrue(flash.getFlashAttributes().get("errorMsg").toString().contains("at least 8 characters"));
        verifyNoInteractions(userService);
        verify(userRepository, never()).save(any());
    }

    @Test
    void updateProfileRejectsDuplicatePhoneBeforeSavingPassword() {
        User other = User.builder().id(99L).phoneNumber("9876543210").build();
        when(userRepository.findByPhoneNumber("9876543210")).thenReturn(Optional.of(other));

        RedirectAttributesModelMap flash = new RedirectAttributesModelMap();
        String view = controller.updateProfile(
                userDetails(1L), "Ravi", "9876543210", "oldPass", "NewPass@123", "NewPass@123", flash);

        assertEquals("redirect:/profile", view);
        assertTrue(flash.getFlashAttributes().get("errorMsg").toString().contains("already linked"));
        verifyNoInteractions(userService);
        verify(userRepository, never()).save(any());
    }

    @Test
    void updateProfileSucceedsWhenCurrentPasswordAndRulesAreValid() {
        User user = User.builder().id(1L).password("encoded-old").build();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("oldPass", "encoded-old")).thenReturn(true);
        when(passwordEncoder.encode("NewPass@123")).thenReturn("encoded-new");

        RedirectAttributesModelMap flash = new RedirectAttributesModelMap();
        String view = controller.updateProfile(
                userDetails(1L), "Ravi Kumar", null, "oldPass", "NewPass@123", "NewPass@123", flash);

        assertEquals("redirect:/profile", view);
        assertEquals("Profile updated successfully!", flash.getFlashAttributes().get("successMsg"));
        verify(userService).updateUser(eq(1L), any());
        verify(userRepository).save(user);
        assertEquals("encoded-new", user.getPassword());
    }
}
