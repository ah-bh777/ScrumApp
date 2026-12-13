
package com.ISICOD.ScrumApp.DTOs.Sprint;

import com.ISICOD.ScrumApp.Enums.StatutSprint;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SprintDetailsDTO {

    private Integer sprintId;

    private Integer espaceId;

    private String workspaceName;

    private String titre;

    private String objectif;

    private Integer dureeJours;

    private LocalDateTime commenceDe;

    private LocalDateTime termineA;

    private Integer capaciteMax;

    private LocalDateTime creeA;

    private List<SessionSummaryDTO> pokers;

    private List<SessionSummaryDTO> retros;

    private List<SessionSummaryDTO> dailies;

    private List<SprintStoryDTO> userStories;

    private Integer completedStories;

    private Integer totalStories;

    private Integer completedStoryPoints;

    private Integer totalStoryPoints;

    private Integer progress;

    private StatutSprint statut;

    private Integer capaciteRestante;
}
