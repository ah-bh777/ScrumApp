
package com.ISICOD.ScrumApp.DTOs.Sprint;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record SprintCreateDTO(

        @NotBlank(message = "Le titre du sprint est obligatoire")
        String titre,

        String objectif,

        @NotNull(message = "L'espace est obligatoire")
        Integer espaceId,

        @NotEmpty(message = "Sélectionnez au moins une User Story")
        List<@NotNull(message = "L'identifiant d'une User Story ne peut pas être null") Integer> userStoryIds

) {
}
