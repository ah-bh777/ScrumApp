package com.ISICOD.ScrumApp.Services.Impl.notificationPublisher;

import com.ISICOD.ScrumApp.Entities.Notification;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class NotificationWebSocketPublisher {

    private final SimpMessagingTemplate messagingTemplate;

    public void publish(Notification notification) {

        Integer sprintId = notification.getSprint() != null
                ? notification.getSprint().getId()
                : null;

        Integer sessionId = notification.getSession() != null
                ? notification.getSession().getId()
                : null;

        Integer espaceId = notification.getSprint() != null
                ? notification.getSprint().getEspace().getId()
                : notification.getSession() != null
                ? notification.getSession().getEspace().getId()
                : null;

        NotificationEventDTO event = new NotificationEventDTO(
                notification.getId(),
                notification.getDescription(),
                notification.getEnvoyeA(),
                notification.getLuA(),
                null,
                null,
                sprintId,
                sessionId,
                espaceId
        );

        Integer utilisateurId = notification.getUtilisateur().getId();

        Runnable send = () -> messagingTemplate.convertAndSend(
                "/topic/notifications/" + utilisateurId,
                event
        );

        if (TransactionSynchronizationManager.isActualTransactionActive()
                && TransactionSynchronizationManager.isSynchronizationActive()) {

            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            send.run();
                        }
                    }
            );

        } else {
            send.run();
        }
    }

    public record NotificationEventDTO(
            Integer notificationId,
            String description,
            LocalDateTime envoyeA,
            LocalDateTime luA,
            Integer invitationId,
            Integer actionItemId,
            Integer sprintId,
            Integer sessionId,
            Integer espaceId
    ) {}
}