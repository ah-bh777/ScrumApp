
package com.ISICOD.ScrumApp.Services.Impl;

import com.ISICOD.ScrumApp.DTOs.ActionItemsAndDailyContent.SprintActionItemsAndBlockagesDTO;
import com.ISICOD.ScrumApp.DTOs.Sprint.*;
import com.ISICOD.ScrumApp.Entities.*;
import com.ISICOD.ScrumApp.Enums.*;
import com.ISICOD.ScrumApp.Repositories.*;
import com.ISICOD.ScrumApp.Services.AuthenticatedUserService;
import com.ISICOD.ScrumApp.Services.Builders.SprintActionItemsAndBlockagesBuilder;
import com.ISICOD.ScrumApp.Services.Builders.SprintBuilder;
import com.ISICOD.ScrumApp.Services.SprintCapacityService;
import com.ISICOD.ScrumApp.Services.SprintCompletionService;
import com.ISICOD.ScrumApp.Services.SprintService;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class SprintServiceImpl implements SprintService {

    private final SprintRepository sprintRepository;
    private final SprintBuilder sprintBuilder;
    private final ActionItemRepository actionItemRepository;
    private final DailyContentRepository dailyContentRepository;
    private final SprintActionItemsAndBlockagesBuilder sprintActionItemsAndBlockagesBuilder;
    private final EspaceRepository espaceRepository;
    private final UserStoryRepository userStoryRepository;
    private final SprintUserStoryRepository sprintUserStoryRepository;
    private final AuthenticatedUserService authenticatedUserService;
    private final AppartenanceRepository appartenanceRepository;
    private final SessionRepository sessionRepository;
    private final SprintActivationServiceImpl sprintActivationService;
    private final SprintNotificationServiceImpl sprintNotificationService;
    private final SprintCompletionService sprintCompletionService;
    private final SprintCapacityService sprintCapacityService;
    private final EntityManager entityManager;

    @Override
    @Transactional
    public Sprint createSprint(Sprint sprint) {
        throw new ResponseStatusException(
                HttpStatus.METHOD_NOT_ALLOWED,
                "Utilisez createSprintInEspace pour créer un sprint"
        );
    }

    @Override
    @Transactional
    public SprintResponseDTO createSprintInEspace(SprintCreateDTO request) {

        if (request == null
                || request.espaceId() == null
                || request.titre() == null
                || request.titre().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "L'espace et le titre sont obligatoires"
            );
        }

        Set<Integer> userStoryIds = verifierIds(
                request.userStoryIds(),
                true,
                "Sélectionnez au moins une User Story pour créer un sprint"
        );

        Utilisateur utilisateur = authenticatedUserService.getCurrentUser();

        verifierScrumMaster(request.espaceId(), utilisateur);

        Espace espace = verrouillerEspace(request.espaceId());

        List<UserStory> userStories = chargerUserStories(
                userStoryIds,
                espace.getId()
        );

        Sprint sprint = Sprint.builder()
                .titre(request.titre().trim())
                .objectif(request.objectif())
                .dureeJours(null)
                .commFinanceDeDate(null)
                .termineA(null)
                .capaciteMax(null)
                .creeA(LocalDateTime.now())
                .statut(StatutSprint.PLANIFIE)
                .espace(espace)
                .build();

        Sprint savedSprint = sprintRepository.saveAndFlush(sprint);

        List<SprintUserStory> associations = creerAssociations(
                savedSprint,
                userStories
        );

        sprintUserStoryRepository.saveAllAndFlush(associations);

        sprintNotificationService.notifierChangementStatut(savedSprint);

        return toResponseDTO(savedSprint);
    }

    @Override
    public SprintResponseDTO activateSprint(
            Integer sprintId,
            Integer dureeJours
    ) {

        Sprint sprint = chargerSprint(sprintId);

        verifierScrumMaster(
                sprint.getEspace().getId(),
                authenticatedUserService.getCurrentUser()
        );

        Sprint activatedSprint = sprintActivationService.activate(
                sprintId,
                dureeJours
        );

        return toResponseDTO(activatedSprint);
    }

    @Override
    @Transactional
    public SprintResponseDTO completeSprint(Integer sprintId) {

        Sprint sprint = chargerSprint(sprintId);

        verifierScrumMaster(
                sprint.getEspace().getId(),
                authenticatedUserService.getCurrentUser()
        );

        Sprint completedSprint = sprintCompletionService.complete(sprintId);

        return toResponseDTO(completedSprint);
    }

    @Override
    @Transactional
    public SprintResponseDTO cancelSprint(Integer sprintId) {

        Sprint sprint = chargerSprintPourModification(sprintId);

        if (sprint.getStatut() != StatutSprint.PLANIFIE
                && sprint.getStatut() != StatutSprint.ACTIF) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Seul un sprint planifié ou actif peut être annulé"
            );
        }

        if (sprint.getStatut() == StatutSprint.ACTIF) {
            verifierAbsenceCeremonieEnCours(sprintId);
        }

        sprint.setStatut(StatutSprint.ANNULE);

        Sprint savedSprint = sprintRepository.saveAndFlush(sprint);

        sprintNotificationService.notifierChangementStatut(savedSprint);

        return toResponseDTO(savedSprint);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SprintResponseDTO> getSprintById(Integer id) {

        Optional<Sprint> sprint = sprintRepository.findById(id);

        sprint.ifPresent(this::verifierConsultation);

        return sprint.map(this::toResponseDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SprintResponseDTO> getAllSprints() {

        Utilisateur utilisateur = authenticatedUserService.getCurrentUser();

        return sprintRepository.findAccessibleSprints(
                        utilisateur.getId(),
                        StatutSprint.PLANIFIE,
                        RoleEspace.SCRUM_MASTER
                )
                .stream()
                .map(this::toResponseDTO)
                .toList();
    }

    @Override
    @Transactional
    public Sprint updateSprint(Integer id, Sprint request) {

        Sprint existing = chargerSprintPourModification(id);

        verifierSprintModifiable(existing);

        if (request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Les données du sprint sont obligatoires"
            );
        }

        if (request.getCommFinanceDeDate() != null
                || request.getTermineA() != null
                || request.getEspace() != null
                || request.getStatut() != null
                || request.getCreeA() != null
                || request.getCapaciteMax() != null
                || request.getSprintUserStories() != null
                || request.getSessions() != null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Certains champs du sprint ne peuvent pas être modifiés directement"
            );
        }

        appliquerInformationsSprint(
                existing,
                request.getTitre(),
                request.getObjectif()
        );

        if (request.getDureeJours() != null) {
            modifierDureeSprint(
                    existing,
                    request.getDureeJours()
            );
        }

        return sprintRepository.save(existing);
    }

    @Override
    @Transactional
    public SprintDetailsDTO updateSprintDetails(
            Integer sprintId,
            SprintUpdateDTO request
    ) {

        if (request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Les données de modification sont obligatoires"
            );
        }

        Set<Integer> idsToAdd = verifierIds(
                request.userStoryIdsToAdd(),
                false,
                null
        );

        Set<Integer> idsToRetire = verifierIds(
                request.sprintUserStoryIdsToRetire(),
                false,
                null
        );

        Set<Integer> idsToRestore = verifierIds(
                request.sprintUserStoryIdsToRestore(),
                false,
                null
        );

        Set<Integer> intersection = new HashSet<>(idsToRetire);
        intersection.retainAll(idsToRestore);

        if (!intersection.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Une association ne peut pas être retirée et restaurée simultanément"
            );
        }

        Sprint sprint = chargerSprintPourModification(sprintId);
        Integer espaceId = sprint.getEspace().getId();

        verifierSprintModifiable(sprint);

        List<SprintUserStory> associations =
                sprintUserStoryRepository.findBySprintId(sprintId);

        List<SprintUserStory> associationsToRetire = new ArrayList<>();
        List<SprintUserStory> associationsToRestore = new ArrayList<>();

        for (Integer associationId : idsToRetire) {

            SprintUserStory association = trouverAssociation(
                    associations,
                    associationId,
                    sprintId
            );

            if (association.getStatut() == StatutSprintBacklogItem.RETIREE) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "La User Story " + associationId + " est déjà retirée"
                );
            }

            associationsToRetire.add(association);
        }

        for (Integer associationId : idsToRestore) {

            SprintUserStory association = trouverAssociation(
                    associations,
                    associationId,
                    sprintId
            );

            if (association.getStatut() != StatutSprintBacklogItem.RETIREE) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "La User Story " + associationId + " n'est pas retirée"
                );
            }

            associationsToRestore.add(association);
        }

        List<UserStory> userStoriesToAdd = chargerUserStories(
                idsToAdd,
                espaceId
        );

        Set<Integer> existingUserStoryIds = new HashSet<>();

        for (SprintUserStory association : associations) {
            existingUserStoryIds.add(
                    association.getUserStory().getId()
            );
        }

        for (UserStory userStory : userStoriesToAdd) {

            if (existingUserStoryIds.contains(userStory.getId())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "La User Story " + userStory.getId()
                                + " possède déjà une association avec ce sprint. Restaurez-la si elle est retirée."
                );
            }
        }

        long activeStories = associations.stream()
                .filter(association ->
                        association.getStatut()
                                != StatutSprintBacklogItem.RETIREE
                )
                .count();

        long finalActiveStories = activeStories
                - associationsToRetire.size()
                + associationsToRestore.size()
                + userStoriesToAdd.size();

        if (finalActiveStories < 1) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Le sprint doit contenir au moins une User Story non retirée"
            );
        }

        appliquerInformationsSprint(
                sprint,
                request.titre(),
                request.objectif()
        );

        if (request.dureeJours() != null) {
            modifierDureeSprint(
                    sprint,
                    request.dureeJours()
            );
        }

        for (SprintUserStory association : associationsToRetire) {
            association.setStatut(StatutSprintBacklogItem.RETIREE);
        }

        for (SprintUserStory association : associationsToRestore) {
            association.setStatut(StatutSprintBacklogItem.SELECTIONNEE);
        }

        List<SprintUserStory> nouvellesAssociations =
                creerAssociations(sprint, userStoriesToAdd);

        sprintUserStoryRepository.saveAll(associationsToRetire);
        sprintUserStoryRepository.saveAll(associationsToRestore);
        sprintUserStoryRepository.saveAll(nouvellesAssociations);

        sprintRepository.saveAndFlush(sprint);
        sprintUserStoryRepository.flush();

        return construireDetailsActualises(sprintId);
    }

    @Override
    @Transactional
    public void deleteSprint(Integer id) {

        Sprint sprint = chargerSprintPourModification(id);

        if (sprint.getStatut() != StatutSprint.PLANIFIE) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Seul un sprint planifié peut être supprimé"
            );
        }

        cancelSprint(id);
    }

    @Override
    @Transactional(readOnly = true)
    public SprintDetailsDTO getSprintDetails(Integer sprintId) {

        Sprint sprint = chargerSprint(sprintId);

        verifierConsultation(sprint);

        return sprintBuilder.build(sprint);
    }

    @Override
    @Transactional(readOnly = true)
    public SprintActionItemsAndBlockagesDTO getSprintActionItemsAndBlockages(
            Integer sprintId
    ) {

        Sprint sprint = chargerSprint(sprintId);

        verifierConsultation(sprint);

        List<ActionItem> actionItems =
                actionItemRepository.findBySessionSprintId(sprintId);

        List<DailyContent> blockages =
                dailyContentRepository
                        .findBySprintUserStorySprintIdAndTypeContenu(
                                sprintId,
                                TypeDailyContent.BLOCKAGE
                        );

        return sprintActionItemsAndBlockagesBuilder.build(
                sprint,
                actionItems,
                blockages
        );
    }

    @Override
    @Transactional
    public SprintDetailsDTO addUserStoriesToSprint(
            Integer sprintId,
            SprintAddUserStoriesDTO request
    ) {

        if (request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Vous devez sélectionner au moins une User Story"
            );
        }

        Set<Integer> uniqueIds = verifierIds(
                request.userStoryIds(),
                true,
                "Vous devez sélectionner au moins une User Story"
        );

        Sprint sprint = chargerSprintPourModification(sprintId);
        Integer espaceId = sprint.getEspace().getId();

        verifierSprintModifiable(sprint);

        List<UserStory> userStories = chargerUserStories(
                uniqueIds,
                espaceId
        );

        for (UserStory userStory : userStories) {

            boolean dejaAssociee =
                    sprintUserStoryRepository.existsBySprintIdAndUserStoryId(
                            sprintId,
                            userStory.getId()
                    );

            if (dejaAssociee) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "La User Story " + userStory.getId()
                                + " appartient déjà à ce sprint"
                );
            }
        }

        List<SprintUserStory> associations =
                creerAssociations(sprint, userStories);

        sprintUserStoryRepository.saveAll(associations);
        sprintUserStoryRepository.flush();

        return construireDetailsActualises(sprintId);
    }

    @Override
    @Transactional
    public void removeUserStoryFromSprint(
            Integer sprintId,
            Integer sprintUserStoryId
    ) {

        Sprint sprint = chargerSprintPourModification(sprintId);

        verifierSprintModifiable(sprint);

        List<SprintUserStory> associations =
                sprintUserStoryRepository.findBySprintId(sprintId);

        SprintUserStory association = trouverAssociation(
                associations,
                sprintUserStoryId,
                sprintId
        );

        if (association.getStatut() == StatutSprintBacklogItem.RETIREE) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cette User Story est déjà retirée"
            );
        }

        long activeStories = associations.stream()
                .filter(story ->
                        story.getStatut() != StatutSprintBacklogItem.RETIREE
                )
                .count();

        if (activeStories <= 1) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Impossible de retirer la dernière User Story du sprint"
            );
        }

        association.setStatut(StatutSprintBacklogItem.RETIREE);

        sprintUserStoryRepository.saveAndFlush(association);
    }

    @Override
    @Transactional
    public SprintDetailsDTO restoreUserStoryToSprint(
            Integer sprintId,
            Integer sprintUserStoryId
    ) {

        Sprint sprint = chargerSprintPourModification(sprintId);

        verifierSprintModifiable(sprint);

        List<SprintUserStory> associations =
                sprintUserStoryRepository.findBySprintId(sprintId);

        SprintUserStory association = trouverAssociation(
                associations,
                sprintUserStoryId,
                sprintId
        );

        if (association.getStatut() != StatutSprintBacklogItem.RETIREE) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cette User Story n'est pas retirée"
            );
        }

        association.setStatut(StatutSprintBacklogItem.SELECTIONNEE);

        sprintUserStoryRepository.saveAndFlush(association);

        return construireDetailsActualises(sprintId);
    }

    private void modifierDureeSprint(
            Sprint sprint,
            Integer dureeJours
    ) {

        if (dureeJours < 7) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La durée minimale d'un sprint est de 7 jours ouvrés"
            );
        }

        sprint.setDureeJours(dureeJours);

        if (sprint.getStatut() == StatutSprint.PLANIFIE) {
            sprint.setCommFinanceDeDate(null);
            sprint.setTermineA(null);
            sprint.setCapaciteMax(null);
            return;
        }

        if (sprint.getStatut() == StatutSprint.ACTIF) {

            LocalDateTime dateDebut = sprint.getCommFinanceDeDate();

            if (dateDebut == null) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "La date de début du sprint actif est manquante"
                );
            }

            LocalDateTime nouvelleDateFin =
                    SprintWorkingDays.calculerDateFin(
                            dateDebut,
                            dureeJours
                    );

            int nouvelleCapacite =
                    sprintCapacityService.calculerCapacite(
                            sprint.getEspace().getId(),
                            dureeJours
                    );

            sprint.setTermineA(nouvelleDateFin);
            sprint.setCapaciteMax(nouvelleCapacite);
        }
    }

    private Sprint chargerSprint(Integer sprintId) {

        return sprintRepository.findById(sprintId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Sprint introuvable avec id : " + sprintId
                ));
    }

    private Sprint chargerSprintPourModification(Integer sprintId) {

        Sprint sprint = chargerSprint(sprintId);

        Integer espaceId = sprint.getEspace().getId();

        verifierScrumMaster(
                espaceId,
                authenticatedUserService.getCurrentUser()
        );

        verrouillerEspace(espaceId);

        entityManager.refresh(sprint);

        return sprint;
    }

    private Espace verrouillerEspace(Integer espaceId) {

        return espaceRepository.findByIdForUpdate(espaceId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Espace introuvable : " + espaceId
                ));
    }

    private Appartenance verifierAppartenance(
            Integer espaceId,
            Utilisateur utilisateur
    ) {

        return appartenanceRepository
                .findByUtilisateurIdAndEspaceId(
                        utilisateur.getId(),
                        espaceId
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Vous n'êtes pas membre de cet espace"
                ));
    }

    private void verifierScrumMaster(
            Integer espaceId,
            Utilisateur utilisateur
    ) {

        Appartenance appartenance =
                verifierAppartenance(espaceId, utilisateur);

        if (appartenance.getRoleAttribue() != RoleEspace.SCRUM_MASTER) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Cette opération est réservée au Scrum Master"
            );
        }
    }

    private void verifierConsultation(Sprint sprint) {

        Utilisateur utilisateur = authenticatedUserService.getCurrentUser();

        Appartenance appartenance = verifierAppartenance(
                sprint.getEspace().getId(),
                utilisateur
        );

        if (sprint.getStatut() == StatutSprint.PLANIFIE
                && appartenance.getRoleAttribue() != RoleEspace.SCRUM_MASTER) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Seul le Scrum Master peut consulter un sprint planifié"
            );
        }
    }

    private void verifierSprintModifiable(Sprint sprint) {

        if (sprint.getStatut() != StatutSprint.PLANIFIE
                && sprint.getStatut() != StatutSprint.ACTIF) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Seul un sprint planifié ou actif peut être modifié"
            );
        }
    }

    private void appliquerInformationsSprint(
            Sprint sprint,
            String titre,
            String objectif
    ) {

        if (titre != null) {
            if (titre.isBlank()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Le titre du sprint ne peut pas être vide"
                );
            }

            sprint.setTitre(titre.trim());
        }

        if (objectif != null) {
            sprint.setObjectif(objectif);
        }
    }

    private Set<Integer> verifierIds(
            List<Integer> ids,
            boolean obligatoire,
            String messageVide
    ) {

        if (ids == null || ids.isEmpty()) {
            if (obligatoire) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        messageVide
                );
            }

            return Set.of();
        }

        if (ids.stream().anyMatch(id -> id == null)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Les identifiants fournis sont invalides"
            );
        }

        Set<Integer> uniqueIds = new LinkedHashSet<>(ids);

        if (uniqueIds.size() != ids.size()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Un identifiant ne peut pas être sélectionné deux fois"
            );
        }

        return uniqueIds;
    }

    private List<UserStory> chargerUserStories(
            Set<Integer> userStoryIds,
            Integer espaceDestinationId
    ) {

        if (userStoryIds.isEmpty()) {
            return List.of();
        }

        List<UserStory> userStories =
                userStoryRepository.findAllById(userStoryIds);

        if (userStories.size() != userStoryIds.size()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Une ou plusieurs User Stories sont introuvables"
            );
        }

        for (UserStory userStory : userStories) {

            if (userStory.getProductBacklog() == null
                    || userStory.getProductBacklog().getEspace() == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Une User Story ne possède pas de workspace valide"
                );
            }

            Integer sourceEspaceId =
                    userStory.getProductBacklog().getEspace().getId();

            if (!sourceEspaceId.equals(espaceDestinationId)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "La User Story " + userStory.getId()
                                + " n'appartient pas au workspace de ce sprint"
                );
            }
        }

        return userStories;
    }

    private List<SprintUserStory> creerAssociations(
            Sprint sprint,
            List<UserStory> userStories
    ) {

        return userStories.stream()
                .map(userStory -> SprintUserStory.builder()
                        .sprint(sprint)
                        .userStory(userStory)
                        .estimationFinale(userStory.getStoryPoints())
                        .statut(StatutSprintBacklogItem.SELECTIONNEE)
                        .etatExecution(EtatExecutionSprint.A_FAIRE)
                        .build())
                .toList();
    }

    private SprintUserStory trouverAssociation(
            List<SprintUserStory> associations,
            Integer associationId,
            Integer sprintId
    ) {

        return associations.stream()
                .filter(association ->
                        association.getId().equals(associationId)
                )
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Association " + associationId
                                + " introuvable dans le sprint " + sprintId
                ));
    }

    private SprintDetailsDTO construireDetailsActualises(
            Integer sprintId
    ) {

        sprintRepository.flush();
        sprintUserStoryRepository.flush();

        Sprint sprint = chargerSprint(sprintId);

        sprint.setSprintUserStories(
                sprintUserStoryRepository.findBySprintId(sprintId)
        );

        return sprintBuilder.build(sprint);
    }

    private void verifierAbsenceCeremonieEnCours(Integer sprintId) {

        boolean ceremonieEnCours =
                sessionRepository.existsBySprintIdAndStatusIn(
                        sprintId,
                        List.of(
                                StatutSession.ACTIVE,
                                StatutSession.EN_PAUSE
                        )
                );

        if (ceremonieEnCours) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Impossible de terminer ou d'annuler ce sprint : une cérémonie est encore en cours"
            );
        }
    }

    private SprintResponseDTO toResponseDTO(Sprint sprint) {

        return new SprintResponseDTO(
                sprint.getId(),
                sprint.getTitre(),
                sprint.getObjectif(),
                sprint.getDureeJours(),
                sprint.getCommFinanceDeDate(),
                sprint.getTermineA(),
                sprint.getCreeA(),
                sprint.getStatut(),
                sprint.getEspace().getId()
        );
    }
}
