package com.ISICOD.ScrumApp.Services;

import com.ISICOD.ScrumApp.Entities.Utilisateur;
import org.springframework.security.oauth2.jwt.Jwt;

public interface UtilisateurProvisioningService {

    Utilisateur provisionUser(Jwt jwt);

}