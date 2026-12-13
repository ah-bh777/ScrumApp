
package com.ISICOD.ScrumApp.DTOs.Sprint;

import com.ISICOD.ScrumApp.Enums.StatutSprintBacklogItem;

import java.time.LocalDateTime;

public record SprintUserStoryResponseDTO(
        Integer id,
        Integer sprintId,
        Integer userStoryId,
        String userStoryTitre,
        Integer estimationFinale,
        LocalDateTime commitA,
        StatutSprintBacklogItem statut,
        LocalDateTime termineA
) {
}
