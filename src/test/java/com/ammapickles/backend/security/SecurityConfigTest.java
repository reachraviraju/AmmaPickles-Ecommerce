package com.ammapickles.backend.security;

import com.ammapickles.backend.config.OtpStore;
import com.ammapickles.backend.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "jwt.secret=test-secret-key-at-least-32-characters-long-123456")
@AutoConfigureMockMvc
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private OtpStore otpStore;

    @Test
    void registerOtpEndpointsRequireCsrfAndArePublic() throws Exception {
        mockMvc.perform(post("/register/send-otp")
                        .param("email", "test@example.com")
                        .param("name", "Test"))
                .andExpect(status().isForbidden());

        when(userRepository.existsByEmail("test@example.com")).thenReturn(true);
        mockMvc.perform(post("/register/send-otp")
                        .with(csrf())
                        .param("email", "test@example.com")
                        .param("name", "Test"))
                .andExpect(status().isBadRequest());

        when(otpStore.validate("test@example.com", "123456")).thenReturn("ok");
        mockMvc.perform(post("/register/verify-otp")
                        .with(csrf())
                        .param("email", "test@example.com")
                        .param("otp", "123456"))
                .andExpect(status().isOk());
    }

    @Test
    void errorEndpointIsPublicWithoutLogin() throws Exception {
        mockMvc.perform(get("/error"))
                .andExpect(result -> {
                    int status = result.getResponse().getStatus();
                    if (status == 401 || status == 403) {
                        throw new AssertionError("Expected /error to be public, got " + status);
                    }
                });
    }
}
