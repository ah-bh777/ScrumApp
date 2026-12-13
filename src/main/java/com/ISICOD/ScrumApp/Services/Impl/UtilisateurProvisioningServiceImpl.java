
package com.ISICOD.ScrumApp.Services.Impl;

import com.ISICOD.ScrumApp.Entities.Utilisateur;
import com.ISICOD.ScrumApp.Repositories.UtilisateurRepository;
import com.ISICOD.ScrumApp.Services.UtilisateurProvisioningService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class UtilisateurProvisioningServiceImpl
        implements UtilisateurProvisioningService {

    private final UtilisateurRepository utilisateurRepository;
    private final TransactionTemplate transactionTemplate;

    @Override
    public Utilisateur provisionUser(Jwt jwt) {

        String keycloakId = jwt.getSubject();

        return utilisateurRepository.findByKeycloakId(keycloakId)
                .orElseGet(() -> createUser(jwt));
    }

    private Utilisateur createUser(Jwt jwt) {

        String keycloakId = jwt.getSubject();
        String email = jwt.getClaimAsString("email");
        String prenom = jwt.getClaimAsString("given_name");
        String nom = jwt.getClaimAsString("family_name");

        if (keycloakId == null || keycloakId.isBlank()
                || email == null || email.isBlank()
                || prenom == null || prenom.isBlank()
                || nom == null || nom.isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "Informations utilisateur incomplètes dans Keycloak"
            );
        }

        if (utilisateurRepository.findByEmail(email).isPresent()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cette adresse email est déjà associée à un autre compte"
            );
        }

        try {

            return transactionTemplate.execute(status -> {

                Utilisateur utilisateur = new Utilisateur();

                utilisateur.setKeycloakId(keycloakId);
                utilisateur.setEmail(email);
                utilisateur.setPrenom(prenom);
                utilisateur.setNom(nom);

                return utilisateurRepository.saveAndFlush(utilisateur);
            });

        } catch (DataIntegrityViolationException exception) {

            return utilisateurRepository.findByKeycloakId(keycloakId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Impossible de créer le compte utilisateur",
                            exception
                    ));
        }
    }
}
