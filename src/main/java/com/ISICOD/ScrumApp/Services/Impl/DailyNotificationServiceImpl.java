package com.ISICOD.ScrumApp.Services.Impl;

import com.ISICOD.ScrumApp.Entities.Appartenance;
import com.ISICOD.ScrumApp.Entities.Notification;
import com.ISICOD.ScrumApp.Entities.Session;
import com.ISICOD.ScrumApp.Entities.Utilisateur;
import com.ISICOD.ScrumApp.Repositories.AppartenanceRepository;
import com.ISICOD.ScrumApp.Repositories.NotificationRepository;
import com.ISICOD.ScrumApp.Services.Impl.notificationPublisher.NotificationWebSocketPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DailyNotificationServiceImpl {

    private final NotificationRepository notificationRepository;
    private final AppartenanceRepository appartenanceRepository;
    private final NotificationWebSocketPublisher notificationWebSocketPublisher;


    @Transactional
    public void notifierDebutDaily(Session session) {
        String description = "Le Daily Scrum \""
                + session.getTitre()
                + "\" du sprint \""
                + session.getSprint().getTitre()
                + "\" a commencé.";

        creerNotifications(session, description);
    }

    @Transactional
    public void notifierFinDaily(Session session) {
        String description = "Le Daily Scrum \""
                + session.getTitre()
                + "\" du sprint \""
                + session.getSprint().getTitre()
                + "\" est terminé.";

        creerNotifications(session, description);
    }

    private void creerNotifications(
            Session session,
            String description
    ) {

        List<Appartenance> appartenances =
                appartenanceRepository.findByEspaceId(
                        session.getEspace().getId()
                );

        Map<Integer, Utilisateur> destinataires = new LinkedHashMap<>();

        for (Appartenance appartenance : appartenances) {
            Utilisateur utilisateur = appartenance.getUtilisateur();

            if (utilisateur != null && utilisateur.getId() != null) {
                destinataires.putIfAbsent(
                        utilisateur.getId(),
                        utilisateur
                );
            }
        }

        List<Notification> notifications = destinataires.values()
                .stream()
                .map(utilisateur -> Notification.builder()
                        .description(description)
                        .utilisateur(utilisateur)
                        .sprint(session.getSprint())
                        .session(session)
                        .build())
                .toList();

        List<Notification> savedNotifications =
                notificationRepository.saveAllAndFlush(notifications);

        savedNotifications.forEach(notificationWebSocketPublisher::publish);
    }
}