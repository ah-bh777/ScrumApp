
package com.ISICOD.ScrumApp.DTOs.Sprint;

import com.ISICOD.ScrumApp.Enums.StatutSprint;

import java.time.LocalDateTime;

public record SprintResponseDTO(
        Integer id,
        String titre,
        String objectif,
        Integer dureeJours,
        LocalDateTime commFinanceDeDate,
        LocalDateTime termineA,
        LocalDateTime creeA,
        StatutSprint statut,
        Integer espaceId
) {
}
