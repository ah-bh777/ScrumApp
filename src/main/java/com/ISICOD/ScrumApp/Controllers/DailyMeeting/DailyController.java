
package com.ISICOD.ScrumApp.Controllers.DailyMeeting;

import com.ISICOD.ScrumApp.DTOs.DailyMeeting.*;
import com.ISICOD.ScrumApp.Services.DailyMeeting.DailyService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/daily")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:4200")
public class DailyController {

    private final DailyService dailyService;

    @GetMapping("/{sessionId}")
    public ResponseEntity<DailyDTO> getDaily(
            @PathVariable Integer sessionId) {
        return ResponseEntity.ok(dailyService.getDaily(sessionId));
    }

    @GetMapping("/sprints/{sprintId}/stories")
    public ResponseEntity<List<DailyStoryOptionDTO>> getDailyStories(
            @PathVariable Integer sprintId) {
        return ResponseEntity.ok(dailyService.getDailyStories(sprintId));
    }

    @PostMapping("/workspaces/{espaceId}/sprints/{sprintId}")
    public ResponseEntity<DailyDTO> createDaily(
            @PathVariable Integer espaceId,
            @PathVariable Integer sprintId,
            @RequestBody DailySessionRequestDTO request) {
        DailyDTO daily = dailyService.createDaily(espaceId, sprintId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(daily);
    }

    @PostMapping("/{sessionId}/participants")
    public ResponseEntity<DailyDTO> joinDaily(
            @PathVariable Integer sessionId,
            @RequestBody ParticipantJoinRequestDTO request) {
        return ResponseEntity.ok(dailyService.joinDaily(sessionId, request));
    }

    @PostMapping("/{sessionId}/contents")
    public ResponseEntity<DailyDTO> addContent(
            @PathVariable Integer sessionId,
            @RequestBody DailyContentRequestDTO request) {
        return ResponseEntity.ok(dailyService.addContent(sessionId, request));
    }

    @PutMapping("/{sessionId}/contents/{dailyContentId}")
    public ResponseEntity<DailyDTO> updateContent(
            @PathVariable Integer sessionId,
            @PathVariable Integer dailyContentId,
            @RequestBody DailyContentUpdateDTO request) {
        return ResponseEntity.ok(
                dailyService.updateContent(sessionId, dailyContentId, request)
        );
    }

    @DeleteMapping("/{sessionId}/contents/{dailyContentId}")
    public ResponseEntity<Void> deleteContent(
            @PathVariable Integer sessionId,
            @PathVariable Integer dailyContentId) {
        dailyService.deleteContent(sessionId, dailyContentId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{sessionId}/status")
    public ResponseEntity<DailyDTO> updateSessionStatus(
            @PathVariable Integer sessionId,
            @RequestBody SessionStatusUpdateDTO request) {
        return ResponseEntity.ok(
                dailyService.updateSessionStatus(sessionId, request)
        );
    }

    @GetMapping("/workspaces/{espaceId}/active")
    public ResponseEntity<DailyDTO> getActiveDaily(
            @PathVariable Integer espaceId) {
        return ResponseEntity.ok(dailyService.getActiveDaily(espaceId));
    }

    @PostMapping("/{sessionId}/participants/{participantId}/leave")
    public ResponseEntity<DailyDTO> leaveDaily(
            @PathVariable Integer sessionId,
            @PathVariable Integer participantId) {
        return ResponseEntity.ok(
                dailyService.leaveDaily(sessionId, participantId)
        );
    }

    @PostMapping("/{sessionId}/submissions")
    public ResponseEntity<DailyDTO> submitDaily(
            @PathVariable Integer sessionId,
            @RequestBody DailySubmissionRequestDTO request) {
        return ResponseEntity.ok(dailyService.submitDaily(sessionId, request));
    }

    @DeleteMapping("/{sessionId}/submissions/me")
    public ResponseEntity<DailyDTO> resetMySubmission(
            @PathVariable Integer sessionId) {
        return ResponseEntity.ok(
                dailyService.resetMySubmission(sessionId)
        );
    }
}
