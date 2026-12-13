
package com.ISICOD.ScrumApp.DTOs.Sprint;

import jakarta.validation.constraints.Min;

import java.util.List;

public record SprintUpdateDTO(

        String titre,

        String objectif,

        @Min(
                value = 7,
                message = "La durée minimale d'un sprint est de 7 jours ouvrés"
        )
        Integer dureeJours,

        List<Integer> userStoryIdsToAdd,

        List<Integer> sprintUserStoryIdsToRetire,

        List<Integer> sprintUserStoryIdsToRestore

) {
}
