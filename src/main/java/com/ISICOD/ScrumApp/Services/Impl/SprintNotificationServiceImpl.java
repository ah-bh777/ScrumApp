package com.ISICOD.ScrumApp.Services.Impl;

import com.ISICOD.ScrumApp.Entities.Appartenance;
import com.ISICOD.ScrumApp.Entities.Notification;
import com.ISICOD.ScrumApp.Entities.Sprint;
import com.ISICOD.ScrumApp.Entities.Utilisateur;
import com.ISICOD.ScrumApp.Enums.StatutSprint;
import com.ISICOD.ScrumApp.Repositories.AppartenanceRepository;
import com.ISICOD.ScrumApp.Repositories.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.ISICOD.ScrumApp.Services.Impl.notificationPublisher.NotificationWebSocketPublisher;

@Service
@RequiredArgsConstructor
public class SprintNotificationServiceImpl {

    private final NotificationRepository notificationRepository;
    private final AppartenanceRepository appartenanceRepository;
    private final NotificationWebSocketPublisher notificationWebSocketPublisher;


    @Transactional
    public void notifierChangementStatut(Sprint sprint) {

        String description = construireDescription(sprint);

        List<Appartenance> appartenances =
                appartenanceRepository.findByEspaceId(
                        sprint.getEspace().getId()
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
                        .sprint(sprint)
                        .build())
                .toList();

        List<Notification> savedNotifications =
                notificationRepository.saveAllAndFlush(notifications);

        savedNotifications.forEach(notificationWebSocketPublisher::publish);
    }

    private String construireDescription(Sprint sprint) {

        StatutSprint statut = sprint.getStatut();

        return switch (statut) {
            case PLANIFIE ->
                    "Le sprint \"" + sprint.getTitre() + "\" a été planifié.";

            case ACTIF ->
                    "Le sprint \"" + sprint.getTitre() + "\" a démarré.";

            case ANNULE ->
                    "Le sprint \"" + sprint.getTitre() + "\" a été annulé.";

            case TERMINE ->
                    "Le sprint \"" + sprint.getTitre() + "\" est terminé.";
        };
    }
}