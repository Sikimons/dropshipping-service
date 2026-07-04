package com.dropshipping.adapters.out.notification;

import com.dropshipping.application.port.out.NotificationPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Component
public class NotificationAdapter implements NotificationPort {

    private static final Logger log = LoggerFactory.getLogger(NotificationAdapter.class);

    @Value("${notification.analyst.email}")
    private String analystEmail;

    @Value("${notification.commercial-team.email}")
    private String commercialTeamEmail;

    @Override
    public void notifyOrderAccepted(UUID orderId, UUID providerId, LocalDate estimatedDate) {
        sendWithRetry(
                () -> doSendOrderAccepted(orderId, providerId, estimatedDate, analystEmail),
                orderId, "ORDER_ACCEPTED", analystEmail
        );
    }

    @Override
    public void notifyOrderRejected(UUID orderId, UUID providerId, String reason) {
        sendWithRetry(
                () -> doSendOrderRejected(orderId, providerId, reason, commercialTeamEmail),
                orderId, "ORDER_REJECTED", commercialTeamEmail
        );
    }

    private void sendWithRetry(Runnable send, UUID orderId, String notificationType, String recipient) {
        try {
            send.run();
            log.info("Notification sent: type={} orderId={} recipient={}", notificationType, orderId, recipient);
        } catch (Exception firstAttemptEx) {
            log.warn("Notification failed (first attempt): type={} orderId={} recipient={} error={}",
                    notificationType, orderId, recipient, firstAttemptEx.getMessage());
            try {
                Thread.sleep(1000);
                send.run();
                log.info("Notification sent (retry): type={} orderId={} recipient={}", notificationType, orderId, recipient);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                logPermanentFailure(orderId, notificationType, recipient);
            } catch (Exception retryEx) {
                logPermanentFailure(orderId, notificationType, recipient);
            }
        }
    }

    private void logPermanentFailure(UUID orderId, String notificationType, String recipient) {
        log.error("NOTIFICATION_PERMANENT_FAILURE orderId={} notificationType={} recipientEmail={} failedAt={}",
                orderId, notificationType, recipient, Instant.now());
    }

    private void doSendOrderAccepted(UUID orderId, UUID providerId, LocalDate estimatedDate, String analystEmail) {
        log.info("[NOTIFICATION] Order accepted — orderId={} providerId={} estimatedDate={} recipient={}",
                orderId, providerId, estimatedDate, analystEmail);
    }

    private void doSendOrderRejected(UUID orderId, UUID providerId, String reason, String commercialTeamEmail) {
        log.info("[NOTIFICATION] Order rejected — orderId={} providerId={} recipient={}",
                orderId, providerId, commercialTeamEmail);
    }
}
