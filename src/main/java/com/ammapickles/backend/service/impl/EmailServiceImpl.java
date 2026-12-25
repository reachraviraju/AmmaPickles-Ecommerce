package com.ammapickles.backend.service.impl;

import com.ammapickles.backend.service.EmailService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailServiceImpl implements EmailService {

    @Value("${app.mail.from:reachraviraju@gmail.com}")
    private String fromEmail;

    private final ObjectMapper objectMapper;

    // COMMON EMAIL HELPER
    private boolean sendEmail(String toEmail, String subject, String htmlContent) {
        try {
            String apiKey = System.getenv("BREVO_API_KEY");
            if (apiKey == null || apiKey.isBlank()) {
                log.warn("BREVO_API_KEY is not set. Email to {} was not sent.", toEmail);
                return false;
            }

            URL url = new URL("https://api.brevo.com/v3/smtp/email");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();

            conn.setRequestMethod("POST");
            conn.setRequestProperty("accept", "application/json");
            conn.setRequestProperty("api-key", apiKey);
            conn.setRequestProperty("content-type", "application/json");
            conn.setDoOutput(true);

            // Fast timeouts so free tier never hangs
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(5000);

            Map<String, Object> payload = Map.of(
                    "sender", Map.of("email", fromEmail, "name", "Amma Pickles"),
                    "to", List.of(Map.of("email", toEmail)),
                    "subject", subject,
                    "htmlContent", htmlContent
            );

            byte[] jsonBytes = objectMapper.writeValueAsBytes(payload);

            try (OutputStream os = conn.getOutputStream()) {
                os.write(jsonBytes);
                os.flush();
            }

            int responseCode = conn.getResponseCode();

            if (responseCode != 201) {
                log.error("Email failed for {} | Response: {}", toEmail, responseCode);
                return false;
            }

            log.info("Email sent to {} | Response: {}", toEmail, responseCode);
            return true;

        } catch (Exception e) {
            log.error("Failed to send email to {}", toEmail, e);
            return false;
        }
    }

    private String escapeHtml(String value) {
        return value == null ? "" : HtmlUtils.htmlEscape(value);
    }

    @Override
    public boolean sendOtpEmail(String toEmail, String username, String otp) {
        String html = "<h2>Amma Pickles</h2>"
                + "<p>Hello " + escapeHtml(username) + ",</p>"
                + "<p>Your OTP is:</p>"
                + "<h1 style='letter-spacing:5px;'>" + escapeHtml(otp) + "</h1>"
                + "<p>Valid for 10 minutes.</p>";

        return sendEmail(toEmail, "Amma Pickles — Your OTP Code", html);
    }

    @Async
    @Override
    public void sendWelcomeEmail(String toEmail, String username) {
        String html = "<h2>Welcome to Amma Pickles 🌶️</h2>"
                + "<p>Hello " + escapeHtml(username) + ",</p>"
                + "<p>Your account is ready.</p>"
                + "<p>Happy Shopping!</p>";

        sendEmail(toEmail, "Welcome to Amma Pickles!", html);
    }

    @Async
    @Override
    public void sendPasswordResetEmail(String toEmail, String username, String resetLink) {
        String html = "<h2>Password Reset</h2>"
                + "<p>Hello " + escapeHtml(username) + ",</p>"
                + "<p>Click below to reset your password:</p>"
                + "<a href='" + escapeHtml(resetLink) + "'>Reset Password</a>";

        sendEmail(toEmail, "Reset Your Password", html);
    }

    @Async
    @Override
    public void sendOrderConfirmationEmail(String toEmail, String username,
                                              Long orderId, BigDecimal grandTotal) {

        String html = "<h2>Order Confirmed 🎉</h2>"
                + "<p>Hello " + escapeHtml(username) + ",</p>"
                + "<p>Your order has been placed successfully!</p>"
                + "<p><b>Order ID:</b> #" + orderId + "</p>"
                + "<p><b>Amount:</b> ₹" + grandTotal + "</p>";

        sendEmail(toEmail, "Order #" + orderId + " Confirmed!", html);
    }
}
