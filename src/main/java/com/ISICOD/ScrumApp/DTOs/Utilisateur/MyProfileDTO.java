package com.ISICOD.ScrumApp.DTOs.Utilisateur;

import java.time.LocalDate;

public record MyProfileDTO(
        Integer id,
        String nom,
        String prenom,
        String email,
        String telephone,
        LocalDate creeA
) {
}
