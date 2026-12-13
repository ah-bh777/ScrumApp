package com.ISICOD.ScrumApp.DTOs.UserStory;

import com.ISICOD.ScrumApp.Enums.PrioriteUserStory;

import java.time.LocalDateTime;

public record UserStoryResponseDTO(
        Integer id,
        String titre,
        String description,
        PrioriteUserStory priorite,
        Integer storyPoints,
        LocalDateTime creeA,
        Integer espaceId,
        Integer productBacklogId
) {
}