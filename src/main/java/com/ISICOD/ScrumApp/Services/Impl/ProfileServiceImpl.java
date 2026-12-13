
package com.ISICOD.ScrumApp.Services.Impl;

import com.ISICOD.ScrumApp.DTOs.Profile.ProfileDTO;
import com.ISICOD.ScrumApp.Entities.*;
import com.ISICOD.ScrumApp.Repositories.*;
import com.ISICOD.ScrumApp.Services.AuthenticatedUserService;
import com.ISICOD.ScrumApp.Services.Builders.ProfileBuilder;
import com.ISICOD.ScrumApp.Services.ProfileService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProfileServiceImpl implements ProfileService {

    private final AppartenanceRepository appartenanceRepository;
    private final InvitationRepository invitationRepository;
    private final ActionItemRepository actionItemRepository;
    private final ParticipantSessionRepository participantSessionRepository;
    private final NotificationRepository notificationRepository;

    private final ProfileBuilder profileBuilder;
    private final AuthenticatedUserService authenticatedUserService;

    @Override
    public ProfileDTO getMyProfile() {

        Utilisateur utilisateur = authenticatedUserService.getCurrentUser();

        Integer utilisateurId = utilisateur.getId();

        List<Appartenance> appartenances =
                appartenanceRepository
                        .getAppartenanceByUtilisateurId(utilisateurId);

        List<Invitation> invitations =
                invitationRepository
                        .findByUtilisateurId(utilisateurId);

        List<ActionItem> actionItems =
                actionItemRepository
                        .findByAssigneAId(utilisateurId);

        List<ParticipantSession> participations =
                participantSessionRepository
                        .findByUtilisateurId(utilisateurId);

        List<Notification> notifications =
                notificationRepository
                        .findByUtilisateurId(utilisateurId);

        return profileBuilder.build(
                utilisateur,
                appartenances,
                invitations,
                actionItems,
                participations,
                notifications
        );
    }

    @Override
    public ProfileDTO getMyActivity() {
        return getMyProfile();
    }
}
