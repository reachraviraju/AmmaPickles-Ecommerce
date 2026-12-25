package com.ammapickles.backend.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ExceptionHandlerRoutingTest {

    @RestController
    static class TestRestController {
        @GetMapping("/test-api/missing")
        String missing() {
            throw new ResourceNotFoundException("Pickle not found");
        }
    }

    @Controller
    static class TestViewController {
        @GetMapping("/test-view/boom")
        String boom() {
            throw new RuntimeException("Unexpected boom");
        }

        @GetMapping("/test-view/missing")
        String missing() {
            throw new ResourceNotFoundException("Page not found");
        }
    }

    @Test
    void restControllerUsesGlobalExceptionHandlerAndReturnsJson404() throws Exception {
        MockMvc mockMvc = MockMvcBuilders
                .standaloneSetup(new TestRestController())
                .setControllerAdvice(new ViewExceptionHandler(), new GlobalExceptionHandler())
                .build();

        mockMvc.perform(get("/test-api/missing"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Pickle not found"));
    }

    @Test
    void viewControllerUsesViewExceptionHandlerWithRealStatusCodes() throws Exception {
        MockMvc mockMvc = MockMvcBuilders
                .standaloneSetup(new TestViewController())
                .setControllerAdvice(new ViewExceptionHandler(), new GlobalExceptionHandler())
                .build();

        mockMvc.perform(get("/test-view/missing"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error"))
                .andExpect(model().attribute("status", 404))
                .andExpect(model().attribute("message", "Page not found"));

        mockMvc.perform(get("/test-view/boom"))
                .andExpect(status().isInternalServerError())
                .andExpect(view().name("error"))
                .andExpect(model().attribute("status", 500));
    }
}
