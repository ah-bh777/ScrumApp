package com.ISICOD.ScrumApp.DTOs.Utilisateur;

public record CurrentUserDTO(
        Integer id,
        String nom,
        String prenom,
        String email
) {
}