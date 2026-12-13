
package com.ISICOD.ScrumApp.Services.Impl;

import com.ISICOD.ScrumApp.Entities.Sprint;
import com.ISICOD.ScrumApp.Enums.StatutSprint;
import com.ISICOD.ScrumApp.Enums.StatutSprintBacklogItem;
import com.ISICOD.ScrumApp.Repositories.EspaceRepository;
import com.ISICOD.ScrumApp.Repositories.SprintRepository;
import com.ISICOD.ScrumApp.Repositories.SprintUserStoryRepository;
import com.ISICOD.ScrumApp.Services.SprintCapacityService;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class SprintActivationServiceImpl {

    private final SprintRepository sprintRepository;
    private final EspaceRepository espaceRepository;
    private final SprintUserStoryRepository sprintUserStoryRepository;
    private final SprintNotificationServiceImpl sprintNotificationService;
    private final SprintCapacityService sprintCapacityService;
    private final EntityManager entityManager;

    @Transactional
    public Sprint activate(Integer sprintId, Integer dureeJours) {

        Sprint sprint = sprintRepository.findById(sprintId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Sprint introuvable"
                ));

        Integer espaceId = sprint.getEspace().getId();

        espaceRepository.findByIdForUpdate(espaceId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Espace introuvable"
                ));

        entityManager.refresh(sprint);

        if (sprint.getStatut() != StatutSprint.PLANIFIE) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Seul un sprint planifié peut être activé"
            );
        }

        Integer dureeEffective = dureeJours != null
                ? dureeJours
                : sprint.getDureeJours();

        if (dureeEffective == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Définissez une durée avant d'activer le sprint"
            );
        }

        if (dureeEffective < 7) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La durée minimale d'un sprint est de 7 jours ouvrés"
            );
        }

        boolean aucuneUserStoryActive = sprintUserStoryRepository
                .findBySprintId(sprintId)
                .stream()
                .noneMatch(association ->
                        association.getStatut()
                                != StatutSprintBacklogItem.RETIREE
                );

        if (aucuneUserStoryActive) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Impossible d'activer ce sprint : sélectionnez au moins une User Story non retirée"
            );
        }

        if (sprintRepository.existsByEspaceIdAndStatut(
                espaceId,
                StatutSprint.ACTIF
        )) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Un autre sprint est déjà actif dans cet espace"
            );
        }

        LocalDateTime dateDebut = LocalDateTime.now();

        LocalDateTime dateFin = SprintWorkingDays.calculerDateFin(
                dateDebut,
                dureeEffective
        );

        int capacite = sprintCapacityService.calculerCapacite(
                espaceId,
                dureeEffective
        );

        sprint.setDureeJours(dureeEffective);
        sprint.setCommFinanceDeDate(dateDebut);
        sprint.setTermineA(dateFin);
        sprint.setCapaciteMax(capacite);
        sprint.setStatut(StatutSprint.ACTIF);

        Sprint savedSprint = sprintRepository.saveAndFlush(sprint);

        sprintNotificationService.notifierChangementStatut(savedSprint);

        return savedSprint;
    }
}
