
package com.ISICOD.ScrumApp.Controllers;

import com.ISICOD.ScrumApp.DTOs.ActionItemsAndDailyContent.SprintActionItemsAndBlockagesDTO;
import com.ISICOD.ScrumApp.DTOs.Sprint.*;
import com.ISICOD.ScrumApp.Services.SprintService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/sprints")
@RequiredArgsConstructor
public class SprintController {

    private final SprintService sprintService;

    @PostMapping
    public ResponseEntity<SprintResponseDTO> createSprint(
            @Valid @RequestBody SprintCreateDTO request
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(sprintService.createSprintInEspace(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getSprintById(
            @PathVariable Integer id
    ) {
        return sprintService.getSprintById(id)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity
                        .status(HttpStatus.NOT_FOUND)
                        .body(Map.of(
                                "message", "Sprint introuvable",
                                "id", id
                        )));
    }

    @GetMapping
    public ResponseEntity<List<SprintResponseDTO>> getAllSprints() {
        return ResponseEntity.ok(
                sprintService.getAllSprints()
        );
    }

    @PatchMapping("/{id}")
    public ResponseEntity<SprintDetailsDTO> updateSprint(
            @PathVariable Integer id,
            @Valid @RequestBody SprintUpdateDTO request
    ) {
        return ResponseEntity.ok(
                sprintService.updateSprintDetails(id, request)
        );
    }


    @PatchMapping("/{id}/activate")
    public ResponseEntity<SprintResponseDTO> activateSprint(
            @PathVariable Integer id,
            @Valid @RequestBody SprintActivateDTO request
    ) {
        return ResponseEntity.ok(
                sprintService.activateSprint(id, request.dureeJours())
        );
    }

    @PatchMapping("/{id}/complete")
    public ResponseEntity<SprintResponseDTO> completeSprint(
            @PathVariable Integer id
    ) {
        return ResponseEntity.ok(
                sprintService.completeSprint(id)
        );
    }

    @PatchMapping("/{id}/cancel")
    public ResponseEntity<SprintResponseDTO> cancelSprint(
            @PathVariable Integer id
    ) {
        return ResponseEntity.ok(
                sprintService.cancelSprint(id)
        );
    }

    @GetMapping("/{id}/details")
    public ResponseEntity<SprintDetailsDTO> getSprintDetails(
            @PathVariable Integer id
    ) {
        return ResponseEntity.ok(
                sprintService.getSprintDetails(id)
        );
    }

    @GetMapping("/{sprintId}/action-items")
    public ResponseEntity<SprintActionItemsAndBlockagesDTO> getSprintActionItemsAndBlockages(
            @PathVariable Integer sprintId
    ) {
        return ResponseEntity.ok(
                sprintService.getSprintActionItemsAndBlockages(sprintId)
        );
    }

    @PostMapping("/{id}/user-stories")
    public ResponseEntity<SprintDetailsDTO> addUserStoriesToSprint(
            @PathVariable Integer id,
            @RequestBody SprintAddUserStoriesDTO request
    ) {
        return ResponseEntity.ok(
                sprintService.addUserStoriesToSprint(id, request)
        );
    }

    @DeleteMapping("/{sprintId}/user-stories/{sprintUserStoryId}")
    public ResponseEntity<Void> removeUserStoryFromSprint(
            @PathVariable Integer sprintId,
            @PathVariable Integer sprintUserStoryId
    ) {
        sprintService.removeUserStoryFromSprint(
                sprintId,
                sprintUserStoryId
        );

        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{sprintId}/user-stories/{sprintUserStoryId}/restore")
    public ResponseEntity<SprintDetailsDTO> restoreUserStoryToSprint(
            @PathVariable Integer sprintId,
            @PathVariable Integer sprintUserStoryId
    ) {
        return ResponseEntity.ok(
                sprintService.restoreUserStoryToSprint(
                        sprintId,
                        sprintUserStoryId
                )
        );
    }
}
