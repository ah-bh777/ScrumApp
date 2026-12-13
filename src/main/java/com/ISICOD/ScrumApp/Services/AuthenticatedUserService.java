package com.ISICOD.ScrumApp.Services;

import com.ISICOD.ScrumApp.Entities.Utilisateur;

public interface AuthenticatedUserService {

    Utilisateur getCurrentUser();

}