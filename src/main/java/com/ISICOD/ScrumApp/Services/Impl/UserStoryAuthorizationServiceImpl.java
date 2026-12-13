package com.ISICOD.ScrumApp.Services.Impl;

import com.ISICOD.ScrumApp.Entities.Appartenance;
import com.ISICOD.ScrumApp.Entities.Utilisateur;
import com.ISICOD.ScrumApp.Enums.RoleEspace;
import com.ISICOD.ScrumApp.Repositories.AppartenanceRepository;
import com.ISICOD.ScrumApp.Services.AuthenticatedUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class UserStoryAuthorizationServiceImpl {

    private final AppartenanceRepository appartenanceRepository;
    private final AuthenticatedUserService authenticatedUserService;

    public void verifierDroitModification(Integer espaceId) {

        Utilisateur utilisateur = authenticatedUserService.getCurrentUser();

        Appartenance appartenance = appartenanceRepository
                .findByUtilisateurIdAndEspaceId(utilisateur.getId(), espaceId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Vous n'êtes pas membre de cet espace"
                ));

        RoleEspace role = appartenance.getRoleAttribue();

        if (role != RoleEspace.PRODUCT_OWNER
                && role != RoleEspace.SCRUM_MASTER) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Seuls le Product Owner et le Scrum Master peuvent modifier les User Stories"
            );
        }
    }

    public void verifierDroitLecture(Integer espaceId) {

        Utilisateur utilisateur = authenticatedUserService.getCurrentUser();

        appartenanceRepository
                .findByUtilisateurIdAndEspaceId(
                        utilisateur.getId(),
                        espaceId
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Vous n'êtes pas autorisé à consulter les User Stories de cet espace"
                ));
    }
}