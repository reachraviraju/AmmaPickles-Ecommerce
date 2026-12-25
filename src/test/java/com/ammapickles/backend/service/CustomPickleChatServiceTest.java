package com.ammapickles.backend.service;

import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertNull;

class CustomPickleChatServiceTest {

    @Test
    void processMessageIsNotTransactionalSoDbConnectionIsReleasedBeforeGeminiCall() throws Exception {
        Method method = CustomPickleChatService.class.getMethod(
                "processMessage", String.class, String.class, Long.class);
        assertNull(method.getAnnotation(Transactional.class));
        assertNull(CustomPickleChatService.class.getAnnotation(Transactional.class));
    }
}
