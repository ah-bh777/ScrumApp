
package com.ISICOD.ScrumApp.Services;

import com.ISICOD.ScrumApp.DTOs.ActionItemsAndDailyContent.SprintActionItemsAndBlockagesDTO;
import com.ISICOD.ScrumApp.DTOs.Sprint.SprintAddUserStoriesDTO;
import com.ISICOD.ScrumApp.DTOs.Sprint.SprintCreateDTO;
import com.ISICOD.ScrumApp.DTOs.Sprint.SprintDetailsDTO;
import com.ISICOD.ScrumApp.DTOs.Sprint.SprintResponseDTO;
import com.ISICOD.ScrumApp.DTOs.Sprint.SprintUpdateDTO;
import com.ISICOD.ScrumApp.Entities.Sprint;

import java.util.List;
import java.util.Optional;

public interface SprintService {

    Sprint createSprint(Sprint sprint);

    Optional<SprintResponseDTO> getSprintById(Integer id);

    List<SprintResponseDTO> getAllSprints();

    Sprint updateSprint(Integer id, Sprint sprint);

    SprintDetailsDTO updateSprintDetails(
            Integer sprintId,
            SprintUpdateDTO request
    );

    void deleteSprint(Integer id);

    SprintDetailsDTO getSprintDetails(Integer sprintId);

    SprintActionItemsAndBlockagesDTO getSprintActionItemsAndBlockages(
            Integer sprintId
    );

    SprintResponseDTO createSprintInEspace(SprintCreateDTO request);

    SprintResponseDTO activateSprint(Integer sprintId, Integer dureeJours);

    SprintResponseDTO completeSprint(Integer sprintId);

    SprintResponseDTO cancelSprint(Integer sprintId);

    SprintDetailsDTO addUserStoriesToSprint(
            Integer sprintId,
            SprintAddUserStoriesDTO request
    );

    void removeUserStoryFromSprint(
            Integer sprintId,
            Integer sprintUserStoryId
    );

    SprintDetailsDTO restoreUserStoryToSprint(
            Integer sprintId,
            Integer sprintUserStoryId
    );
}
