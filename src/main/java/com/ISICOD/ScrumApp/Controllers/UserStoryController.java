
package com.ISICOD.ScrumApp.Controllers;

import com.ISICOD.ScrumApp.DTOs.UserStory.UserStoryCreateDTO;
import com.ISICOD.ScrumApp.DTOs.UserStory.UserStoryResponseDTO;
import com.ISICOD.ScrumApp.DTOs.UserStory.UserStoryUpdateDTO;
import com.ISICOD.ScrumApp.Services.UserStoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/user-stories")
@RequiredArgsConstructor
public class UserStoryController {

    private final UserStoryService userStoryService;

    @PostMapping("/espace/{espaceId}")
    public ResponseEntity<UserStoryResponseDTO> createUserStoryInEspace(
            @PathVariable Integer espaceId,
            @RequestBody UserStoryCreateDTO request
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(userStoryService.createUserStoryInEspace(espaceId, request));
    }


    @GetMapping("/espace/{espaceId}")
    public ResponseEntity<List<UserStoryResponseDTO>> getUserStoriesByEspace(
            @PathVariable Integer espaceId
    ) {
        return ResponseEntity.ok(
                userStoryService.getUserStoriesByEspace(espaceId)
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserStoryResponseDTO> getUserStoryById(
            @PathVariable Integer id
    ) {
        return ResponseEntity.ok(
                userStoryService.getUserStoryDetails(id)
        );
    }

    @PatchMapping("/{id}")
    public ResponseEntity<UserStoryResponseDTO> updateUserStory(
            @PathVariable Integer id,
            @RequestBody UserStoryUpdateDTO request
    ) {
        return ResponseEntity.ok(
                userStoryService.updateUserStoryDetails(id, request)
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUserStory(
            @PathVariable Integer id
    ) {
        userStoryService.deleteUserStory(id);

        return ResponseEntity.noContent().build();
    }
}
