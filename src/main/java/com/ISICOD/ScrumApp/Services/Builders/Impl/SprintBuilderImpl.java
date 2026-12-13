
package com.ISICOD.ScrumApp.Services.Builders.Impl;

import com.ISICOD.ScrumApp.DTOs.Sprint.*;
import com.ISICOD.ScrumApp.Entities.Session;
import com.ISICOD.ScrumApp.Entities.Sprint;
import com.ISICOD.ScrumApp.Entities.SprintUserStory;
import com.ISICOD.ScrumApp.Enums.EtatExecutionSprint;
import com.ISICOD.ScrumApp.Enums.StatutSprintBacklogItem;
import com.ISICOD.ScrumApp.Enums.TypeSessionCode;
import com.ISICOD.ScrumApp.Services.Builders.SprintBuilder;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SprintBuilderImpl implements SprintBuilder {

    @Override
    public SprintDetailsDTO build(Sprint sprint) {

        List<SprintUserStory> sprintUserStories =
                sprint.getSprintUserStories() == null
                        ? List.of()
                        : sprint.getSprintUserStories();

        List<SprintStoryDTO> stories = sprintUserStories
                .stream()
                .map(this::buildStory)
                .toList();

        List<SessionSummaryDTO> pokers =
                sprint.getSessions() == null
                        ? List.of()
                        : sprint.getSessions()
                        .stream()
                        .filter(session ->
                                session.getTypeSession() != null
                                        && session.getTypeSession().getCode()
                                        == TypeSessionCode.POKER
                        )
                        .map(this::buildSessionSummary)
                        .toList();

        List<SessionSummaryDTO> retros =
                sprint.getSessions() == null
                        ? List.of()
                        : sprint.getSessions()
                        .stream()
                        .filter(session ->
                                session.getTypeSession() != null
                                        && session.getTypeSession().getCode()
                                        == TypeSessionCode.RETRO
                        )
                        .map(this::buildSessionSummary)
                        .toList();

        List<SessionSummaryDTO> dailies =
                sprint.getSessions() == null
                        ? List.of()
                        : sprint.getSessions()
                        .stream()
                        .filter(session ->
                                session.getTypeSession() != null
                                        && session.getTypeSession().getCode()
                                        == TypeSessionCode.DAILY
                        )
                        .map(this::buildSessionSummary)
                        .toList();

        List<SprintUserStory> activeStories = sprintUserStories
                .stream()
                .filter(story ->
                        story.getStatut() != StatutSprintBacklogItem.RETIREE
                )
                .toList();

        int totalStories = activeStories.size();

        int completedStories = (int) activeStories
                .stream()
                .filter(story ->
                        story.getEtatExecution() == EtatExecutionSprint.TERMINEE
                )
                .count();

        int totalStoryPoints = activeStories
                .stream()
                .mapToInt(story ->
                        story.getEstimationFinale() == null
                                ? 0
                                : story.getEstimationFinale()
                )
                .sum();

        int completedStoryPoints = activeStories
                .stream()
                .filter(story ->
                        story.getEtatExecution() == EtatExecutionSprint.TERMINEE
                )
                .mapToInt(story ->
                        story.getEstimationFinale() == null
                                ? 0
                                : story.getEstimationFinale()
                )
                .sum();

        int progress = totalStories == 0
                ? 0
                : (completedStories * 100) / totalStories;

        Integer capaciteMax = sprint.getCapaciteMax();

        Integer capaciteRestante = capaciteMax == null
                ? null
                : capaciteMax - totalStoryPoints;

        return SprintDetailsDTO.builder()
                .sprintId(sprint.getId())
                .espaceId(
                        sprint.getEspace() != null
                                ? sprint.getEspace().getId()
                                : null
                )
                .workspaceName(
                        sprint.getEspace() != null
                                ? sprint.getEspace().getNom()
                                : null
                )
                .titre(sprint.getTitre())
                .objectif(sprint.getObjectif())
                .dureeJours(sprint.getDureeJours())
                .commenceDe(sprint.getCommFinanceDeDate())
                .termineA(sprint.getTermineA())
                .statut(sprint.getStatut())
                .capaciteMax(capaciteMax)
                .capaciteRestante(capaciteRestante)
                .creeA(sprint.getCreeA())
                .pokers(pokers)
                .retros(retros)
                .dailies(dailies)
                .userStories(stories)
                .completedStories(completedStories)
                .totalStories(totalStories)
                .completedStoryPoints(completedStoryPoints)
                .totalStoryPoints(totalStoryPoints)
                .progress(progress)
                .build();
    }

    private SprintStoryDTO buildStory(
            SprintUserStory sprintUserStory
    ) {

        return SprintStoryDTO.builder()
                .sprintUserStoryId(sprintUserStory.getId())
                .userStoryId(sprintUserStory.getUserStory().getId())
                .titre(sprintUserStory.getUserStory().getTitre())
                .description(sprintUserStory.getUserStory().getDescription())
                .priorite(sprintUserStory.getUserStory().getPriorite())
                .storyPoints(sprintUserStory.getUserStory().getStoryPoints())
                .estimationFinale(sprintUserStory.getEstimationFinale())
                .planningStatus(sprintUserStory.getStatut())
                .executionStatus(sprintUserStory.getEtatExecution())
                .commitA(sprintUserStory.getCommitA())
                .termineA(sprintUserStory.getTermineA())
                .assigneeId(
                        sprintUserStory.getAssigneA() != null
                                ? sprintUserStory.getAssigneA().getId()
                                : null
                )
                .assigneeNom(
                        sprintUserStory.getAssigneA() != null
                                ? sprintUserStory.getAssigneA().getNom()
                                : null
                )
                .assigneePrenom(
                        sprintUserStory.getAssigneA() != null
                                ? sprintUserStory.getAssigneA().getPrenom()
                                : null
                )
                .build();
    }

    private SessionSummaryDTO buildSessionSummary(
            Session session
    ) {

        return SessionSummaryDTO.builder()
                .sessionId(session.getId())
                .statut(session.getStatus())
                .commenceA(session.getCommenceA())
                .termineA(session.getTermineA())
                .build();
    }
}
