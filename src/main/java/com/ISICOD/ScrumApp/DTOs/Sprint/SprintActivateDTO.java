
package com.ISICOD.ScrumApp.DTOs.Sprint;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record SprintActivateDTO(
        @NotNull(message = "La durée du sprint est obligatoire")
        @Min(value = 7, message = "La durée minimale d'un sprint est de 7 jours")
        Integer dureeJours
) {
}
