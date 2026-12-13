
package com.ISICOD.ScrumApp.DTOs.Espace;

public record CreateEspaceRequest(
        String nom,
        String nomEquipe,
        Integer capacite
) {}
