package com.railway.service;

import com.railway.model.Booking;
import com.railway.model.NotificationRecord;
import com.railway.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notificationRepository;
    private final RestClient restClient;

    @Autowired(required = false)
    private JavaMailSender mailSender;

    @Value("${app.notifications.slack.webhook-url:}")
    private String slackWebhookUrl;

    @Value("${app.notifications.email.enabled:false}")
    private boolean emailEnabled;

    @Value("${app.notifications.email.from:noreply@railway-demo.local}")
    private String emailFrom;

    @Value("${app.notifications.email.to:}")
    private String emailTo;

    @Value("${spring.mail.host:}")
    private String mailHost;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
        this.restClient = RestClient.create();
    }

    public void notifyBookingEvent(Booking booking, String event) {
        String summary = buildSummary(booking, event);
        sendSlackNotification(booking.getId(), event, summary);
        sendEmailNotification(booking.getId(), event, summary);
    }

    public List<NotificationRecord> getNotificationsByBookingId(String bookingId) {
        return notificationRepository.findByBookingIdOrderByCreatedAtDesc(bookingId);
    }

    private void sendSlackNotification(String bookingId, String event, String summary) {
        if (!StringUtils.hasText(slackWebhookUrl)) {
            notificationRepository.save(new NotificationRecord(
                    bookingId, "SLACK", event, "SKIPPED",
                    "Slack webhook not configured (set SLACK_WEBHOOK_URL to enable)"));
            return;
        }
        try {
            restClient.post()
                    .uri(slackWebhookUrl)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("text", summary))
                    .retrieve()
                    .toBodilessEntity();
            notificationRepository.save(new NotificationRecord(
                    bookingId, "SLACK", event, "SENT", "Slack notification delivered"));
        } catch (Exception ex) {
            log.warn("Slack notification failed for booking {}: {}", bookingId, ex.getMessage());
            notificationRepository.save(new NotificationRecord(
                    bookingId, "SLACK", event, "FAILED", "Slack delivery failed: " + ex.getMessage()));
        }
    }

    private void sendEmailNotification(String bookingId, String event, String summary) {
        if (!emailEnabled || mailSender == null || !StringUtils.hasText(mailHost) || !StringUtils.hasText(emailTo)) {
            notificationRepository.save(new NotificationRecord(
                    bookingId, "EMAIL", event, "SKIPPED",
                    "Email notification not configured (set EMAIL_NOTIFICATIONS_ENABLED=true and SMTP env vars)"));
            return;
        }
        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setFrom(emailFrom);
            msg.setTo(emailTo);
            msg.setSubject("[DEMO RAILWAY] " + event + " - " + bookingId);
            msg.setText(summary);
            mailSender.send(msg);
            notificationRepository.save(new NotificationRecord(
                    bookingId, "EMAIL", event, "SENT", "Email notification delivered"));
        } catch (Exception ex) {
            log.warn("Email notification failed for booking {}: {}", bookingId, ex.getMessage());
            notificationRepository.save(new NotificationRecord(
                    bookingId, "EMAIL", event, "FAILED", "Email delivery failed: " + ex.getMessage()));
        }
    }

    private String buildSummary(Booking booking, String event) {
        return String.format(
                "[DEMO RESERVATION] Event: %s | Ref: %s | Train: %s %s | Route: %s -> %s | Date: %s | Class: %s | Passengers: %d | Fare: INR %.2f | Status: %s",
                event,
                booking.getBookingReference(),
                booking.getTrainNumber() != null ? booking.getTrainNumber() : "-",
                booking.getTrainName() != null ? booking.getTrainName() : "-",
                booking.getSource(),
                booking.getDestination(),
                booking.getJourneyDate(),
                booking.getTravelClass(),
                booking.getPassengers().size(),
                booking.getTotalFare(),
                booking.getStatus());
    }
}
