package com.ISICOD.ScrumApp.DTOs.UserStory;


import com.ISICOD.ScrumApp.Enums.PrioriteUserStory;

public record UserStoryCreateDTO(
        String titre,
        String description,
        PrioriteUserStory priorite,
        Integer storyPoints
) {
}
