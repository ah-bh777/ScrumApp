package com.ISICOD.ScrumApp.Services.Impl;

import com.ISICOD.ScrumApp.DTOs.Espace.*;
import com.ISICOD.ScrumApp.Entities.Appartenance;
import com.ISICOD.ScrumApp.Entities.Espace;
import com.ISICOD.ScrumApp.Enums.EtatExecutionSprint;
import com.ISICOD.ScrumApp.Enums.StatutSprintBacklogItem;
import com.ISICOD.ScrumApp.Exceptions.ConflictException;
import com.ISICOD.ScrumApp.Exceptions.ForbiddenException;
import com.ISICOD.ScrumApp.Repositories.AppartenanceRepository;
import com.ISICOD.ScrumApp.Repositories.EspaceRepository;
import com.ISICOD.ScrumApp.Services.Builders.EspaceMemberBuilder;
import com.ISICOD.ScrumApp.Services.Builders.EspaceMemberListBuilder;
import com.ISICOD.ScrumApp.Services.EspaceService;
import com.ISICOD.ScrumApp.Services.SprintCapacityService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import com.ISICOD.ScrumApp.DTOs.Espace.CreateEspaceRequest;
import com.ISICOD.ScrumApp.DTOs.Espace.CreateEspaceResponse;
import com.ISICOD.ScrumApp.Entities.Utilisateur;
import com.ISICOD.ScrumApp.Enums.RoleEspace;
import com.ISICOD.ScrumApp.Repositories.UtilisateurRepository;

import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import com.ISICOD.ScrumApp.Exceptions.ResourceNotFoundException;
import com.ISICOD.ScrumApp.Exceptions.BadRequestException;
import com.ISICOD.ScrumApp.Services.AppartenanceService;import com.ISICOD.ScrumApp.Entities.ProductBacklog;
import com.ISICOD.ScrumApp.Repositories.ProductBacklogRepository;import com.ISICOD.ScrumApp.Services.AuthenticatedUserService;

@Service
@RequiredArgsConstructor
public class EspaceServiceImpl implements EspaceService {

    private final EspaceRepository espaceRepository;
    private final AppartenanceRepository appartenanceRepository;
    private final EspaceMemberListBuilder espaceMemberListBuilder;
    private final UtilisateurRepository utilisateurRepository;
    private final EntityManager entityManager;
    private final AppartenanceService appartenanceService;
    private final ProductBacklogRepository productBacklogRepository;
    private final AuthenticatedUserService authenticatedUserService;
    private final SprintCapacityService sprintCapacityService;


    @Override
    @Transactional
    public Espace createEspace(Espace espace) {



        Espace savedEspace = espaceRepository.save(espace);

        ProductBacklog productBacklog = ProductBacklog.builder()
                .espace(savedEspace)
                .creeA(LocalDateTime.now())
                .build();

        productBacklogRepository.save(productBacklog);

        return savedEspace;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Espace> getEspaceById(Integer id) {

        Optional<Espace> espace = espaceRepository.findById(id);

        if (espace.isEmpty()) {
            return Optional.empty();
        }

        Integer utilisateurId = authenticatedUserService
                .getCurrentUser()
                .getId();

        appartenanceRepository
                .findByUtilisateurIdAndEspaceId(utilisateurId, id)
                .orElseThrow(() -> new ForbiddenException(
                        "Vous n'êtes pas autorisé à consulter cet espace."
                ));

        return espace;
    }

    @Override
    public List<Espace> getAllEspaces() {
        return espaceRepository.findAll();
    }

    @Override
    @Transactional
    public Espace updateEspace(Integer id, Espace espace) {

        Espace existingEspace = espaceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Espace introuvable : " + id
                ));

        Integer utilisateurId = authenticatedUserService
                .getCurrentUser()
                .getId();

        Appartenance appartenance = appartenanceRepository
                .findByUtilisateurIdAndEspaceId(utilisateurId, id)
                .orElseThrow(() -> new ForbiddenException(
                        "Vous n'appartenez pas à cet espace."
                ));

        if (appartenance.getRoleAttribue() != RoleEspace.SCRUM_MASTER) {
            throw new ForbiddenException(
                    "Seul le Scrum Master peut modifier cet espace."
            );
        }

        if (espace.getNom() != null) {
            existingEspace.setNom(espace.getNom());
        }

        if (espace.getNomEquipe() != null) {
            existingEspace.setNomEquipe(espace.getNomEquipe());
        }

        if (espace.getEstActive() != null) {
            existingEspace.setEstActive(espace.getEstActive());
        }

        if (espace.getCapacite() != null) {
            existingEspace.setCapacite(espace.getCapacite());
        }

        return espaceRepository.save(existingEspace);
    }

    @Override
    @Transactional
    public void deleteEspace(Integer id) {

        Espace espace = espaceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Espace introuvable : " + id
                ));

        Integer utilisateurId = authenticatedUserService
                .getCurrentUser()
                .getId();

        Appartenance appartenance = appartenanceRepository
                .findByUtilisateurIdAndEspaceId(utilisateurId, id)
                .orElseThrow(() -> new ForbiddenException(
                        "Vous n'appartenez pas à cet espace."
                ));

        if (appartenance.getRoleAttribue() != RoleEspace.SCRUM_MASTER) {
            throw new ForbiddenException(
                    "Seul le Scrum Master peut supprimer cet espace."
            );
        }

        espaceRepository.delete(espace);
    }


    @Override
    @Transactional(readOnly = true)
    public EspaceDashboardDTO getDashboard(Integer espaceId) {

        Espace espace = espaceRepository.findById(espaceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Espace introuvable avec id : " + espaceId
                ));

        Integer utilisateurId = authenticatedUserService
                .getCurrentUser()
                .getId();

        appartenanceRepository
                .findByUtilisateurIdAndEspaceId(utilisateurId, espaceId)
                .orElseThrow(() -> new ForbiddenException(
                        "Vous n'êtes pas autorisé à consulter le dashboard de cet espace."
                ));

        List<EspaceMemberDTO> membres = espace.getAppartenances()
                .stream()
                .map(app -> EspaceMemberDTO.builder()
                        .utilisateurId(app.getUtilisateur().getId())
                        .nom(app.getUtilisateur().getNom())
                        .prenom(app.getUtilisateur().getPrenom())
                        .role(app.getRoleAttribue())
                        .build())
                .toList();

        List<UserStoryResumeDTO> backlog =
                espace.getProductBacklog() == null
                        || espace.getProductBacklog().getUserStories() == null
                        ? List.of()
                        : espace.getProductBacklog()
                        .getUserStories()
                        .stream()
                        .map(story -> UserStoryResumeDTO.builder()
                                .id(story.getId())
                                .titre(story.getTitre())
                                .priorite(story.getPriorite())
                                .storyPoints(story.getStoryPoints())
                                .build())
                        .toList();

        List<SprintDashboardDTO> sprints = espace.getSprints() == null
                ? List.of()
                : espace.getSprints()
                .stream()
                .map(sprint -> {

                    List<com.ISICOD.ScrumApp.Entities.SprintUserStory> associations =
                            sprint.getSprintUserStories() == null
                                    ? List.of()
                                    : sprint.getSprintUserStories();

                    List<StoryPreviewDTO> previewStories = associations
                            .stream()
                            .map(sus -> StoryPreviewDTO.builder()
                                    .sprintUserStoryId(sus.getId())
                                    .titre(sus.getUserStory().getTitre())
                                    .storyPoints(sus.getUserStory().getStoryPoints())
                                    .planningStatus(sus.getStatut())
                                    .executionStatus(sus.getEtatExecution())
                                    .estimationFinale(sus.getEstimationFinale())
                                    .build())
                            .toList();

                    List<com.ISICOD.ScrumApp.Entities.SprintUserStory> activeStories =
                            associations.stream()
                                    .filter(story ->
                                            story.getStatut()
                                                    != StatutSprintBacklogItem.RETIREE
                                    )
                                    .toList();

                    int totalStories = activeStories.size();

                    int totalStoryPoints = activeStories
                            .stream()
                            .mapToInt(story ->
                                    story.getEstimationFinale() == null
                                            ? 0
                                            : story.getEstimationFinale()
                            )
                            .sum();

                    Integer capaciteMax = sprint.getCapaciteMax();

                    Integer capaciteRestante = capaciteMax == null
                            ? null
                            : capaciteMax - totalStoryPoints;

                    return SprintDashboardDTO.builder()
                            .sprintId(sprint.getId())
                            .titre(sprint.getTitre())
                            .objectif(sprint.getObjectif())
                            .commenceDe(sprint.getCommFinanceDeDate())
                            .termineA(sprint.getTermineA())
                            .statut(sprint.getStatut())
                            .totalStories(totalStories)
                            .totalStoryPoints(totalStoryPoints)
                            .capacite(capaciteMax)
                            .capaciteRestante(capaciteRestante)
                            .previewStories(previewStories)
                            .build();
                })
                .toList();

        return EspaceDashboardDTO.builder()
                .espaceId(espace.getId())
                .nom(espace.getNom())
                .nomEquipe(espace.getNomEquipe())
                .capacite(espace.getCapacite())
                .estActive(espace.getEstActive())
                .membres(membres)
                .productBacklog(backlog)
                .sprints(sprints)
                .build();
    }


    @Override
    @Transactional(readOnly = true)
    public List<EspaceMemberListDTO> getEspaceMembers(
            Integer espaceId
    ) {

        Espace espace = espaceRepository.findById(espaceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Espace introuvable : " + espaceId
                ));

        Integer utilisateurId = authenticatedUserService
                .getCurrentUser()
                .getId();

        appartenanceRepository
                .findByUtilisateurIdAndEspaceId(utilisateurId, espace.getId())
                .orElseThrow(() -> new ForbiddenException(
                        "Vous n'êtes pas autorisé à consulter les membres de cet espace."
                ));

        return appartenanceRepository
                .findByEspaceId(espaceId)
                .stream()
                .map(espaceMemberListBuilder::build)
                .toList();
    }



    @Override
    @Transactional
    public CreateEspaceResponse createEspaceWithScrumMaster(
            CreateEspaceRequest request
    ) {
        if (request.nom() == null || request.nom().isBlank()) {
            throw new BadRequestException(
                    "Le nom de l'espace est obligatoire."
            );
        }

        if (request.nomEquipe() != null && request.nomEquipe().isBlank()) {
            throw new BadRequestException(
                    "Le nom de l'équipe ne peut pas être vide."
            );
        }

        if (request.capacite() == null || request.capacite() < 1) {
            throw new BadRequestException(
                    "La capacité doit être supérieure à zéro."
            );
        }

        Utilisateur createur = authenticatedUserService.getCurrentUser();

        Espace espace = Espace.builder()
                .nom(request.nom().trim())
                .nomEquipe(request.nomEquipe())
                .capacite(request.capacite())
                .estActive(true)
                .build();

        espace = espaceRepository.save(espace);

        ProductBacklog productBacklog = ProductBacklog.builder()
                .espace(espace)
                .creeA(LocalDateTime.now())
                .build();

        productBacklogRepository.save(productBacklog);

        Appartenance appartenance = Appartenance.builder()
                .utilisateur(createur)
                .espace(espace)
                .roleAttribue(RoleEspace.SCRUM_MASTER)
                .rejointA(LocalDateTime.now())
                .build();

        appartenanceRepository.save(appartenance);

        return new CreateEspaceResponse(
                espace.getId(),
                espace.getNom(),
                espace.getNomEquipe(),
                espace.getCapacite(),
                espace.getEstActive(),
                createur.getId(),
                appartenance.getRoleAttribue()
        );
    }



    @Override
    @Transactional(readOnly = true)
    public List<UserEspaceDTO> getEspacesByUtilisateur(
            Integer utilisateurId
    ) {

        if (!utilisateurRepository.existsById(utilisateurId)) {
            throw new ResourceNotFoundException(
                    "Utilisateur introuvable : " + utilisateurId
            );
        }

        return appartenanceRepository
                .getAppartenanceByUtilisateurId(utilisateurId)
                .stream()
                .map(appartenance -> {

                    Espace espace = appartenance.getEspace();

                    return new UserEspaceDTO(
                            espace.getId(),
                            espace.getNom(),
                            espace.getNomEquipe(),
                            espace.getCapacite(),
                            espace.getEstActive(),
                            espace.getCreeA(),
                            appartenance.getRoleAttribue()
                    );
                })
                .toList();
    }


    @Override
    @Transactional
    public void changerRoleMembre(
            Integer espaceId,
            Integer membreId,
            ChangeMemberRoleRequest request
    ) {

        Utilisateur acteur = authenticatedUserService.getCurrentUser();
        Integer acteurId = acteur.getId();

        if (espaceId == null || espaceId <= 0
                || membreId == null || membreId <= 0
                || request == null
                || acteurId == null
                || acteurId <= 0
                || request.role() == null) {

            throw new IllegalArgumentException(
                    "Les identifiants et le nouveau rôle sont obligatoires."
            );
        }

        Espace espace = espaceRepository.findById(espaceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Espace introuvable : " + espaceId
                ));

        if (!Boolean.TRUE.equals(espace.getEstActive())) {
            throw new ConflictException("Cet espace est inactif.");
        }

    // Verify that the actor belongs to the workspace
            if (!appartenanceService.estMembre(acteurId, espaceId)) {
                throw new ForbiddenException(
                        "Vous n'appartenez pas à cet espace."
                );
            }

    // Only a Scrum Master can change member roles
            if (!appartenanceService.estScrumMaster(acteurId, espaceId)) {
                throw new ForbiddenException(
                        "Seul un Scrum Master peut modifier les rôles."
                );
            }

        Appartenance membre = appartenanceRepository
                .findByUtilisateurIdAndEspaceId(membreId, espaceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Ce membre n'appartient pas à cet espace."
                ));

        if (membre.getRoleAttribue() == RoleEspace.SCRUM_MASTER) {
            throw new ConflictException(
                    "Le rôle du Scrum Master ne peut pas être modifié."
            );
        }

        if (request.role() == RoleEspace.SCRUM_MASTER) {
            throw new ConflictException(
                    "Impossible d'attribuer le rôle SCRUM_MASTER."
            );
        }

        if (membre.getRoleAttribue() == request.role()) {
            throw new ConflictException(
                    "Ce membre possède déjà ce rôle."
            );
        }

        membre.setRoleAttribue(request.role());
        appartenanceRepository.save(membre);
    }


    @Override
    @Transactional
    public void supprimerMembre(Integer espaceId, Integer membreId) {

        Espace espace = espaceRepository.findByIdForUpdate(espaceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Espace introuvable : " + espaceId
                ));

        Utilisateur acteur = authenticatedUserService.getCurrentUser();

        Appartenance appartenanceActeur = appartenanceRepository
                .findByUtilisateurIdAndEspaceId(
                        acteur.getId(),
                        espaceId
                )
                .orElseThrow(() -> new ForbiddenException(
                        "Vous n'appartenez pas à cet espace."
                ));

        if (appartenanceActeur.getRoleAttribue() != RoleEspace.SCRUM_MASTER) {
            throw new ForbiddenException(
                    "Seul le Scrum Master peut supprimer un membre."
            );
        }

        Appartenance appartenanceMembre = appartenanceRepository
                .findByUtilisateurIdAndEspaceId(
                        membreId,
                        espaceId
                )
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Membre introuvable dans cet espace."
                ));

        if (appartenanceMembre.getRoleAttribue() == RoleEspace.SCRUM_MASTER) {
            throw new ForbiddenException(
                    "Le Scrum Master ne peut pas être supprimé directement."
            );
        }

        appartenanceRepository.delete(appartenanceMembre);
        appartenanceRepository.flush();

        sprintCapacityService.recalculerCapacitesEspace(espaceId);
    }


    @Override
    @Transactional
    public void quitterEspace(Integer espaceId) {

        Espace espace = espaceRepository.findByIdForUpdate(espaceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Espace introuvable : " + espaceId
                ));

        Utilisateur utilisateur = authenticatedUserService.getCurrentUser();

        Appartenance appartenance = appartenanceRepository
                .findByUtilisateurIdAndEspaceId(
                        utilisateur.getId(),
                        espace.getId()
                )
                .orElseThrow(() -> new ForbiddenException(
                        "Vous n'appartenez pas à cet espace."
                ));

        if (appartenance.getRoleAttribue() == RoleEspace.SCRUM_MASTER) {
            throw new ConflictException(
                    "Le Scrum Master doit transférer son rôle avant de quitter l'espace."
            );
        }

        appartenanceRepository.delete(appartenance);
        appartenanceRepository.flush();

        sprintCapacityService.recalculerCapacitesEspace(espaceId);
    }

    @Override
    @Transactional
    public void transfererScrumMaster(
            Integer espaceId,
            TransferScrumMasterRequest request
    ) {

        Utilisateur acteur = authenticatedUserService.getCurrentUser();
        Integer acteurId = acteur.getId();

        // 1. Validate request
        if (espaceId == null || espaceId <= 0
                || request == null
                || acteurId == null
                || acteurId <= 0
                || request.nouveauScrumMasterId() == null
                || request.nouveauScrumMasterId() <= 0) {

            throw new IllegalArgumentException(
                    "Les identifiants de l'espace et des utilisateurs sont obligatoires."
            );
        }

        // 2. Prevent self-transfer
        if (acteurId.equals(request.nouveauScrumMasterId())) {
            throw new ConflictException(
                    "Vous ne pouvez pas transférer le rôle Scrum Master à vous-même."
            );
        }

        // 3. Lock the workspace to serialize transfers
        Espace espace = espaceRepository.findById(espaceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Espace introuvable : " + espaceId
                ));

        if (espace == null) {
            throw new ResourceNotFoundException(
                    "Espace introuvable : " + espaceId
            );
        }

        // 4. Verify workspace is active
        if (!Boolean.TRUE.equals(espace.getEstActive())) {
            throw new ConflictException(
                    "Impossible de transférer le Scrum Master d'un espace inactif."
            );
        }

        // 5. Find current Scrum Master membership
        Appartenance appartenanceActeur = appartenanceRepository
                .findByUtilisateurIdAndEspaceId(acteurId, espaceId)
                .orElseThrow(() -> new ForbiddenException(
                        "Vous n'appartenez pas à cet espace."
                ));

        if (appartenanceActeur.getRoleAttribue() != RoleEspace.SCRUM_MASTER) {
            throw new ForbiddenException(
                    "Seul le Scrum Master actuel peut transférer sa responsabilité."
            );
        }

        // 6. Find the new Scrum Master
        Appartenance nouveauScrumMaster = appartenanceRepository
                .findByUtilisateurIdAndEspaceId(
                        request.nouveauScrumMasterId(),
                        espaceId
                )
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Le nouveau Scrum Master doit déjà appartenir à cet espace."
                ));

        // 7. Transfer responsibility
        appartenanceActeur.setRoleAttribue(RoleEspace.MEMBRE);
        nouveauScrumMaster.setRoleAttribue(RoleEspace.SCRUM_MASTER);

        // 8. Save both memberships
        appartenanceRepository.save(appartenanceActeur);
        appartenanceRepository.save(nouveauScrumMaster);
    }

}