
package com.ISICOD.ScrumApp.DTOs.Utilisateur;

import jakarta.validation.constraints.Pattern;

public record UpdateMyProfileRequest(

        @Pattern(
                regexp = "^(?=(?:[^\\p{L}]*\\p{L}){3})\\p{L}+(?:[ '\\u2019-]\\p{L}+)*$",
                message = "Le nom doit contenir au moins 3 lettres et uniquement des lettres, espaces, tirets ou apostrophes."
        )
        String nom,

        @Pattern(
                regexp = "^(?=(?:[^\\p{L}]*\\p{L}){3})\\p{L}+(?:[ '\\u2019-]\\p{L}+) *$",
                message = "Le prénom doit contenir au moins 3 lettres et uniquement des lettres, espaces, tirets ou apostrophes."
        )
        String prenom,

        @Pattern(
                regexp = "^$|^(06|07)[0-9]{8}$",
                message = "Le téléphone doit contenir exactement 10 chiffres et commencer par 06 ou 07."
        )
        String telephone

) {
    public UpdateMyProfileRequest {
        if (nom != null) {
            nom = nom.trim();
        }

        if (prenom != null) {
            prenom = prenom.trim();
        }

        if (telephone != null) {
            telephone = telephone.trim();
        }
    }
}
