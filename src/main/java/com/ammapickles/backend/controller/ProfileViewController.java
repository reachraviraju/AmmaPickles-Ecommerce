package com.ammapickles.backend.controller;

import com.ammapickles.backend.dto.user.UpdateUserRequest;
import com.ammapickles.backend.dto.user.UserResponse;
import com.ammapickles.backend.dto.address.AddressResponse;
import com.ammapickles.backend.entity.User;
import com.ammapickles.backend.exception.ResourceNotFoundException;
import com.ammapickles.backend.repository.CustomOrderRequestRepository;
import com.ammapickles.backend.repository.OrderRepository;
import com.ammapickles.backend.repository.UserRepository;
import com.ammapickles.backend.security.CustomUserDetails;
import com.ammapickles.backend.service.AddressService;
import com.ammapickles.backend.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.regex.Pattern;

@Controller
@RequiredArgsConstructor
public class ProfileViewController {

    private static final Pattern PASSWORD_PATTERN = Pattern.compile(
            "^(?=.*[0-9])(?=.*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>/?]).+$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^[6-9]\\d{9}$");

    private final UserService userService;
    private final AddressService addressService;
    private final OrderRepository orderRepository;
    private final CustomOrderRequestRepository customOrderRequestRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @GetMapping("/profile")
    public String profilePage(@AuthenticationPrincipal CustomUserDetails userDetails, Model model) {
        Long userId = userDetails.getId();
        UserResponse user = userService.getUserById(userId);
        List<AddressResponse> addresses = addressService.getAddressesByUser(userId);

        int customOrdersCount = 0;
        try {
            customOrdersCount = customOrderRequestRepository.findByUserIdOrderByCreatedAtDesc(userId).size();
        } catch (Exception ignored) {}

        model.addAttribute("user", user);
        model.addAttribute("addresses", addresses);
        model.addAttribute("orderCount", orderRepository.countByUserId(userId));
        model.addAttribute("customOrderCount", customOrdersCount);
        model.addAttribute("addressCount", addresses.size());
        model.addAttribute("username", user.getUsername());
        return "profile";
    }

    @PostMapping("/profile/update")
    @Transactional
    public String updateProfile(@AuthenticationPrincipal CustomUserDetails userDetails,
                                @RequestParam String fullName,
                                @RequestParam(required = false) String phone,
                                @RequestParam(required = false) String currentPassword,
                                @RequestParam(required = false) String newPassword,
                                @RequestParam(required = false) String confirmPassword,
                                RedirectAttributes flash) {
        Long userId = userDetails.getId();

        if (fullName == null || fullName.isBlank()) {
            flash.addFlashAttribute("errorMsg", "Full name cannot be blank.");
            return "redirect:/profile";
        }

        String normalizedPhone = (phone != null && !phone.isBlank()) ? phone.trim() : null;
        if (normalizedPhone != null) {
            if (!PHONE_PATTERN.matcher(normalizedPhone).matches()) {
                flash.addFlashAttribute("errorMsg", "Please enter a valid 10-digit Indian mobile number.");
                return "redirect:/profile";
            }
            User phoneOwner = userRepository.findByPhoneNumber(normalizedPhone).orElse(null);
            if (phoneOwner != null && !phoneOwner.getId().equals(userId)) {
                flash.addFlashAttribute("errorMsg", "This mobile number is already linked to another account.");
                return "redirect:/profile";
            }
        }

        // 1. Validate password change before writing anything
        boolean changingPassword = newPassword != null && !newPassword.isBlank();
        User user = null;
        if (changingPassword) {
            user = userRepository.findById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

            if (currentPassword == null || currentPassword.isBlank()
                    || !passwordEncoder.matches(currentPassword, user.getPassword())) {
                flash.addFlashAttribute("errorMsg", "Current password is incorrect.");
                return "redirect:/profile";
            }
            if (!newPassword.equals(confirmPassword)) {
                flash.addFlashAttribute("errorMsg", "Passwords do not match! Please check and re-enter.");
                return "redirect:/profile";
            }
            if (newPassword.length() < 8 || !PASSWORD_PATTERN.matcher(newPassword).matches()) {
                flash.addFlashAttribute("errorMsg",
                        "New password must be at least 8 characters with at least one number and one special character.");
                return "redirect:/profile";
            }
        }

        // 2. Save profile & password together in one transaction
        UpdateUserRequest request = new UpdateUserRequest();
        request.setUsername(fullName.trim());
        request.setPhoneNumber(normalizedPhone);
        userService.updateUser(userId, request);

        if (changingPassword) {
            user.setPassword(passwordEncoder.encode(newPassword));
            userRepository.save(user);
        }

        flash.addFlashAttribute("successMsg", "Profile updated successfully!");
        return "redirect:/profile";
    }
}
