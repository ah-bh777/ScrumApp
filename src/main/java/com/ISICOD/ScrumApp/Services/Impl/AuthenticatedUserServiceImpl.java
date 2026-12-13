
package com.ISICOD.ScrumApp.Services.Impl;

import com.ISICOD.ScrumApp.Entities.Utilisateur;
import com.ISICOD.ScrumApp.Repositories.UtilisateurRepository;
import com.ISICOD.ScrumApp.Services.AuthenticatedUserService;
import com.ISICOD.ScrumApp.Services.UtilisateurProvisioningService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AuthenticatedUserServiceImpl implements AuthenticatedUserService {

    private final UtilisateurRepository utilisateurRepository;
    private final UtilisateurProvisioningService utilisateurProvisioningService;

    @Override
    @Transactional
    public Utilisateur getCurrentUser() {

        var authentication = SecurityContextHolder.getContext().getAuthentication();

        if (!(authentication instanceof JwtAuthenticationToken jwtAuthentication)) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Utilisateur non authentifié"
            );
        }

        var jwt = jwtAuthentication.getToken();
        String keycloakId = jwt.getSubject();

        Utilisateur utilisateur = utilisateurRepository.findByKeycloakId(keycloakId)
                .orElseGet(() -> utilisateurProvisioningService.provisionUser(jwt));

        String email = jwt.getClaimAsString("email");

        if (email != null && !email.isBlank()
                && !email.equals(utilisateur.getEmail())) {

            utilisateur.setEmail(email);
            utilisateur = utilisateurRepository.save(utilisateur);
        }

        return utilisateur;
    }
}
