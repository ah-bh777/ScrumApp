package com.ISICOD.ScrumApp.Services.DailyMeeting;

import com.ISICOD.ScrumApp.DTOs.DailyMeeting.*;
import com.ISICOD.ScrumApp.Entities.Appartenance;
import com.ISICOD.ScrumApp.Entities.DailyContent;
import com.ISICOD.ScrumApp.Entities.DailyStoryReservation;
import com.ISICOD.ScrumApp.Entities.Espace;
import com.ISICOD.ScrumApp.Entities.ParticipantSession;
import com.ISICOD.ScrumApp.Entities.Session;
import com.ISICOD.ScrumApp.Entities.Sprint;
import com.ISICOD.ScrumApp.Entities.SprintUserStory;
import com.ISICOD.ScrumApp.Entities.TypeSession;
import com.ISICOD.ScrumApp.Entities.Utilisateur;
import com.ISICOD.ScrumApp.Enums.DailyEventType;
import com.ISICOD.ScrumApp.Enums.RoleEspace;
import com.ISICOD.ScrumApp.Enums.RoleSession;
import com.ISICOD.ScrumApp.Enums.StatutSession;
import com.ISICOD.ScrumApp.Enums.TypeSessionCode;
import com.ISICOD.ScrumApp.Exceptions.BadRequestException;
import com.ISICOD.ScrumApp.Exceptions.ConflictException;
import com.ISICOD.ScrumApp.Exceptions.ForbiddenException;
import com.ISICOD.ScrumApp.Exceptions.ResourceNotFoundException;
import com.ISICOD.ScrumApp.Repositories.AppartenanceRepository;
import com.ISICOD.ScrumApp.Repositories.DailyContentRepository;
import com.ISICOD.ScrumApp.Repositories.EspaceRepository;
import com.ISICOD.ScrumApp.Repositories.ParticipantSessionRepository;
import com.ISICOD.ScrumApp.Repositories.SessionRepository;
import com.ISICOD.ScrumApp.Repositories.SprintRepository;
import com.ISICOD.ScrumApp.Repositories.SprintUserStoryRepository;
import com.ISICOD.ScrumApp.Repositories.TypeSessionRepository;
import com.ISICOD.ScrumApp.Services.Builders.DailyMeeting.DailyMeetingBuilder;
import com.ISICOD.ScrumApp.Services.AuthenticatedUserService;
import com.ISICOD.ScrumApp.Services.Impl.DailyNotificationServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ISICOD.ScrumApp.Repositories.DailyStoryReservationRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;import com.ISICOD.ScrumApp.Enums.StatutSprint;

@Service
@RequiredArgsConstructor
@Transactional
public class DailyServiceImpl implements DailyService {

    private final AuthenticatedUserService authenticatedUserService;
    private final SessionRepository sessionRepository;
    private final EspaceRepository espaceRepository;
    private final SprintRepository sprintRepository;
    private final TypeSessionRepository typeSessionRepository;
    private final ParticipantSessionRepository participantSessionRepository;
    private final DailyContentRepository dailyContentRepository;
    private final SprintUserStoryRepository sprintUserStoryRepository;
    private final AppartenanceRepository appartenanceRepository;
    private final DailyMeetingBuilder dailyMeetingBuilder;
    private final DailyWebSocketPublisher dailyWebSocketPublisher;
    private final DailyStoryReservationRepository reservationRepository;
    private final DailyNotificationServiceImpl dailyNotificationService;

    @Override
    @Transactional(readOnly = true)
    public DailyDTO getDaily(Integer sessionId) {
        Session session = getSession(sessionId);
        validateDailySession(session);
        requireWorkspaceMembership(session.getEspace().getId());

        List<ParticipantSession> participants = participantSessionRepository.findAll()
                .stream()
                .filter(p -> p.getSession() != null
                        && p.getSession().getId().equals(sessionId)
                        && Boolean.TRUE.equals(p.getActif()))
                .toList();

        List<DailyContent> contents = dailyContentRepository.findBySessionId(sessionId);
        return dailyMeetingBuilder.buildDaily(session, participants, contents);
    }

    @Override
    @Transactional(readOnly = true)
    public DailyDTO getActiveDaily(Integer espaceId) {
        requireWorkspaceMembership(espaceId);
        Session session = sessionRepository
                .findFirstByEspaceIdAndTypeSessionCodeAndStatusOrderByIdDesc(
                        espaceId, TypeSessionCode.DAILY, StatutSession.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Aucune Daily active pour ce workspace."));
        return getDaily(session.getId());
    }

    @Override
    @Transactional(readOnly = true)
    public List<DailyStoryOptionDTO> getDailyStories(Integer sprintId) {
        Sprint sprint = sprintRepository.findById(sprintId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Sprint introuvable : " + sprintId));
        if (sprint.getEspace() == null) {
            throw new ResourceNotFoundException("Aucun espace associé à ce sprint.");
        }
        requireWorkspaceMembership(sprint.getEspace().getId());
        return sprintUserStoryRepository.findBySprintId(sprint.getId())
                .stream().map(dailyMeetingBuilder::buildStoryOption).toList();
    }

    @Override
    public DailyDTO createDaily(
            Integer espaceId,
            Integer sprintId,
            DailySessionRequestDTO request) {

        Espace espace = espaceRepository.findById(espaceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Workspace introuvable : " + espaceId
                ));

        Sprint sprint = sprintRepository.findById(sprintId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Sprint introuvable : " + sprintId
                ));

        Utilisateur utilisateur = authenticatedUserService.getCurrentUser();

        if (sprint.getEspace() == null
                || !sprint.getEspace().getId().equals(espaceId)) {
            throw new BadRequestException(
                    "Le sprint n'appartient pas à ce workspace."
            );
        }

        Appartenance appartenance = appartenanceRepository
                .findByUtilisateurIdAndEspaceId(utilisateur.getId(), espaceId)
                .orElseThrow(() -> new ForbiddenException(
                        "L'utilisateur n'est pas membre de ce workspace."
                ));

        if (appartenance.getRoleAttribue() != RoleEspace.SCRUM_MASTER) {
            throw new ForbiddenException(
                    "Seul le SCRUM_MASTER peut créer une Daily."
            );
        }

        if (sprint.getStatut() != StatutSprint.ACTIF) {
            throw new ConflictException(
                    "Une Daily ne peut être créée que dans un sprint actif."
            );
        }
        TypeSession typeDaily =
                typeSessionRepository
                        .findByCode(TypeSessionCode.DAILY)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Le type de session DAILY n'existe pas."
                                )
                        );

        boolean activeDailyExists =
                sessionRepository
                        .findFirstByEspaceIdAndTypeSessionCodeAndStatusOrderByIdDesc(
                                espaceId,
                                TypeSessionCode.DAILY,
                                StatutSession.ACTIVE
                        )
                        .isPresent();

        if (activeDailyExists) {

            throw new ConflictException(
                    "Une Daily est déjà active dans ce workspace."
            );
        }

        Session session = Session.builder()
                .titre(request.getTitre())
                .commenceA(LocalDateTime.now())
                .status(StatutSession.ACTIVE)
                .creaA(LocalDateTime.now())
                .espace(espace)
                .sprint(sprint)
                .typeSession(typeDaily)
                .build();

        session = sessionRepository.save(session);

        ParticipantSession participant =
                ParticipantSession.builder()
                        .pseudo(
                                utilisateur.getPrenom()
                                        + " "
                                        + utilisateur.getNom()
                        )
                        .estInvite(false)
                        .actif(true)
                        .roleSession(RoleSession.ANIMATEUR)
                        .utilisateur(utilisateur)
                        .session(session)
                        .rejointA(LocalDateTime.now())
                        .build();

        participantSessionRepository.save(participant);
        dailyNotificationService.notifierDebutDaily(session);

        DailyWebSocketEventDTO event =
                DailyWebSocketEventDTO.builder()
                        .event(DailyEventType.DAILY_CREATED)
                        .sessionId(session.getId())
                        .session(
                                dailyMeetingBuilder.buildSession(session)
                        )
                        .build();

        dailyWebSocketPublisher.publishToWorkspace(
                espaceId,
                event
        );

        return getDaily(session.getId());
    }

    @Override
    public DailyDTO joinDaily(
            Integer sessionId,
            ParticipantJoinRequestDTO request) {

        Session session = getSession(sessionId);

        validateDailySession(session);

        if (session.getStatus() == StatutSession.TERMINEE) {

            throw new ConflictException(
                    "Cette Daily est déjà terminée."
            );
        }

        Utilisateur utilisateur = authenticatedUserService.getCurrentUser();

        Appartenance appartenance = appartenanceRepository
                .findByUtilisateurIdAndEspaceId(utilisateur.getId(), session.getEspace().getId())
                .orElseThrow(() -> new ForbiddenException(
                        "L'utilisateur n'est pas membre de ce workspace."));

        RoleSession role = request.getRoleSession();

        if (role == null) {
            role = RoleSession.PARTICIPANT;
        }

        if (role == RoleSession.ANIMATEUR
                && appartenance.getRoleAttribue()
                != RoleEspace.SCRUM_MASTER) {

            throw new ForbiddenException(
                    "Seul le SCRUM_MASTER peut être ANIMATEUR."
            );
        }

        String pseudo = request.getPseudo();

        if (pseudo == null || pseudo.isBlank()) {
            pseudo = utilisateur.getPrenom()
                    + " "
                    + utilisateur.getNom();
        }

        ParticipantSession participant =
                participantSessionRepository
                        .findBySessionIdAndUtilisateurId(
                                sessionId,
                                utilisateur.getId()
                        )
                        .orElse(null);

        if (participant != null) {

            if (Boolean.TRUE.equals(participant.getActif())) {

                throw new ConflictException(
                        "L'utilisateur participe déjà à cette Daily."
                );
            }

            participant.setActif(true);
            participant.setPseudo(pseudo);
            participant.setRoleSession(role);
            participant.setRejointA(LocalDateTime.now());
            participant.setQuitteA(null);

        } else {

            participant =
                    ParticipantSession.builder()
                            .pseudo(pseudo)
                            .estInvite(false)
                            .actif(true)
                            .roleSession(role)
                            .utilisateur(utilisateur)
                            .session(session)
                            .rejointA(LocalDateTime.now())
                            .build();
        }

        participantSessionRepository.save(participant);

        DailyWebSocketEventDTO event =
                DailyWebSocketEventDTO.builder()
                        .event(DailyEventType.PARTICIPANT_JOINED)
                        .sessionId(sessionId)
                        .participant(
                                dailyMeetingBuilder.buildParticipant(
                                        participant,
                                        List.of()
                                )
                        )
                        .build();

        dailyWebSocketPublisher.publish(
                sessionId,
                event
        );

        return getDaily(sessionId);
    }

    @Override
    public DailyDTO leaveDaily(
            Integer sessionId,
            Integer participantId) {

        Session session = getSession(sessionId);

        validateDailySession(session);

        validateActiveDaily(session);

        ParticipantSession participant =
                participantSessionRepository
                        .findById(participantId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Participant introuvable : "
                                                + participantId
                                )
                        );

        if (participant.getSession() == null
                || !participant.getSession().getId().equals(sessionId)) {

            throw new BadRequestException(
                    "Ce participant n'appartient pas à cette Daily."
            );
        }

        Utilisateur utilisateur = authenticatedUserService.getCurrentUser();
        requireWorkspaceMembership(session.getEspace().getId());
        if (participant.getUtilisateur() == null
                || !Objects.equals(participant.getUtilisateur().getId(), utilisateur.getId())) {
            throw new ForbiddenException("Vous ne pouvez quitter que votre propre participation.");
        }

        if (!Boolean.TRUE.equals(participant.getActif())) {

            throw new ConflictException(
                    "Le participant a déjà quitté cette Daily."
            );
        }

        participant.setActif(false);
        participant.setQuitteA(LocalDateTime.now());

        participantSessionRepository.save(participant);

        DailyWebSocketEventDTO event =
                DailyWebSocketEventDTO.builder()
                        .event(DailyEventType.PARTICIPANT_LEFT)
                        .sessionId(sessionId)
                        .participant(
                                dailyMeetingBuilder.buildParticipant(
                                        participant,
                                        List.of()
                                )
                        )
                        .build();

        dailyWebSocketPublisher.publish(
                sessionId,
                event
        );

        return getDaily(sessionId);
    }

    @Override
    public DailyDTO addContent(Integer sessionId, DailyContentRequestDTO request) {
        Session session = getSession(sessionId);
        validateActiveDaily(session);

        if (request == null || request.getParticipantSessionId() == null
                || request.getSprintUserStoryId() == null
                || request.getType() == null
                || request.getDescription() == null
                || request.getDescription().isBlank()) {
            throw new BadRequestException(
                    "participantSessionId, sprintUserStoryId, type et description sont obligatoires."
            );
        }

        Utilisateur utilisateur = authenticatedUserService.getCurrentUser();
        requireWorkspaceMembership(session.getEspace().getId());
        ParticipantSession participant = lockWritingParticipant(
                sessionId, utilisateur.getId(), request.getParticipantSessionId());
        SprintUserStory story = lockAndValidateStory(session, request.getSprintUserStoryId());
        requireOwnedActiveReservation(sessionId, story.getId(), participant);

        DailyContent content = DailyContent.builder()
                .contenu(request.getDescription().trim())
                .typeContenu(request.getType())
                .session(session)
                .participantSession(participant)
                .sprintUserStory(story)
                .build();

        dailyContentRepository.saveAndFlush(content);
        dailyWebSocketPublisher.publish(sessionId, DailyWebSocketEventDTO.builder()
                .event(DailyEventType.CONTENT_ADDED)
                .sessionId(sessionId)
                .content(dailyMeetingBuilder.buildContent(content))
                .build());
        return getDaily(sessionId);
    }

    @Override
    public DailyDTO updateContent(
            Integer sessionId,
            Integer dailyContentId,
            DailyContentUpdateDTO request) {

        Session session = getSession(sessionId);
        validateActiveDaily(session);

        if (request == null) {
            throw new BadRequestException("La requête est obligatoire.");
        }
        Utilisateur utilisateur = authenticatedUserService.getCurrentUser();
        requireWorkspaceMembership(session.getEspace().getId());

        DailyContent content = dailyContentRepository.findById(dailyContentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Contenu Daily introuvable : " + dailyContentId));

        if (!content.getSession().getId().equals(sessionId)) {
            throw new BadRequestException(
                    "Ce contenu n'appartient pas à cette Daily.");
        }

        Integer participantId = content.getParticipantSession().getId();
        ParticipantSession participant = lockContributionOwner(
                sessionId,
                utilisateur.getId(),
                participantId
        );

        SprintUserStory oldStory = content.getSprintUserStory();
        Integer oldStoryId = oldStory == null ? null : oldStory.getId();

        boolean changingStory = Boolean.TRUE.equals(request.getUpdateStory())
                || request.getSprintUserStoryId() != null;

        Integer targetStoryId = changingStory
                ? request.getSprintUserStoryId()
                : oldStoryId;

        List<Integer> storyIds = java.util.stream.Stream
                .of(oldStoryId, targetStoryId)
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .toList();

        java.util.Map<Integer, SprintUserStory> lockedStories =
                new java.util.HashMap<>();

        for (Integer storyId : storyIds) {
            lockedStories.put(
                    storyId,
                    lockAndValidateStory(session, storyId)
            );
        }
        if (targetStoryId != null) {
            requireOwnedActiveReservation(
                    sessionId, targetStoryId, participant);
        }

        content.setSprintUserStory(
                targetStoryId == null
                        ? null
                        : lockedStories.get(targetStoryId)
        );

        if (request.getType() != null) {
            content.setTypeContenu(request.getType());
        }

        if (request.getDescription() != null) {
            if (request.getDescription().isBlank()) {
                throw new BadRequestException(
                        "La description ne peut pas être vide.");
            }

            content.setContenu(request.getDescription().trim());
        }

        dailyContentRepository.saveAndFlush(content);

        dailyWebSocketPublisher.publish(
                sessionId,
                DailyWebSocketEventDTO.builder()
                        .event(DailyEventType.CONTENT_UPDATED)
                        .sessionId(sessionId)
                        .content(dailyMeetingBuilder.buildContent(content))
                        .build()
        );

        return getDaily(sessionId);
    }

    @Override
    public void deleteContent(
            Integer sessionId,
            Integer dailyContentId) {
        Session session = getSession(sessionId);
        validateActiveDaily(session);
        Utilisateur utilisateur = authenticatedUserService.getCurrentUser();
        requireWorkspaceMembership(session.getEspace().getId());
        DailyContent content = dailyContentRepository.findById(dailyContentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Contenu Daily introuvable : " + dailyContentId));
        if (content.getSession() == null
                || !Objects.equals(
                content.getSession().getId(),
                sessionId)) {

            throw new BadRequestException(
                    "Ce contenu n'appartient pas à cette Daily.");
        }
        ParticipantSession participant = lockContributionOwner(
                sessionId,
                utilisateur.getId(),
                content.getParticipantSession().getId()
        );
        SprintUserStory story = content.getSprintUserStory();

        Integer storyId = story != null
                ? story.getId()
                : null;
        if (storyId != null) {

            lockAndValidateStory(session, storyId);

            requireOwnedActiveReservation(
                    sessionId,
                    storyId,
                    participant
            );
        }
        DailyContentDTO deletedContent =
                dailyMeetingBuilder.buildContent(content);
        dailyContentRepository.delete(content);
        dailyContentRepository.flush();
        dailyWebSocketPublisher.publish(
                sessionId,
                DailyWebSocketEventDTO.builder()
                        .event(DailyEventType.CONTENT_DELETED)
                        .sessionId(sessionId)
                        .content(deletedContent)
                        .build()
        );
    }

    @Override
    public DailyDTO resetMySubmission(Integer sessionId) {
        Session session = getSession(sessionId);
        validateActiveDaily(session);
        Utilisateur utilisateur = authenticatedUserService.getCurrentUser();
        requireWorkspaceMembership(session.getEspace().getId());

        ParticipantSession participant = participantSessionRepository
                .findBySessionIdAndUtilisateurId(sessionId, utilisateur.getId())
                .orElseThrow(() -> new ForbiddenException(
                        "Vous ne participez pas à cette Daily."));
        participant = lockContributionOwner(
                sessionId, utilisateur.getId(), participant.getId());

        if (!Boolean.TRUE.equals(participant.getSoumise())) {
            throw new ConflictException("Vous n'avez pas de soumission à réinitialiser.");
        }

        final Integer ownerParticipantId = participant.getId();

        List<DailyContent> ownedContents = dailyContentRepository
                .findBySessionId(sessionId)
                .stream()
                .filter(content -> content.getParticipantSession() != null
                        && Objects.equals(content.getParticipantSession().getId(), ownerParticipantId))
                .toList();
        List<DailyContentDTO> removedContents = ownedContents.stream()
                .map(dailyMeetingBuilder::buildContent)
                .toList();
        List<DailyStoryReservation> ownedReservations = reservationRepository
                .findAll()
                .stream()
                .filter(reservation -> reservation.getSession() != null
                        && Objects.equals(reservation.getSession().getId(), sessionId)
                        && reservation.getParticipantSession() != null
                        && Objects.equals(reservation.getParticipantSession().getId(), ownerParticipantId))
                .toList();

        dailyContentRepository.deleteAll(ownedContents);
        dailyContentRepository.flush();

        reservationRepository.deleteAll(ownedReservations);
        reservationRepository.flush();

        participant.setSoumise(false);
        participant.setSoumise_a(null);
        participantSessionRepository.saveAndFlush(participant);
        for (DailyContentDTO removed : removedContents) {
            dailyWebSocketPublisher.publish(sessionId, DailyWebSocketEventDTO.builder()
                    .event(DailyEventType.CONTENT_DELETED)
                    .sessionId(sessionId)
                    .content(removed)
                    .build());
        }

        dailyWebSocketPublisher.publish(sessionId, DailyWebSocketEventDTO.builder()
                .event(DailyEventType.SUBMISSION_RESET)
                .sessionId(sessionId)
                .participant(dailyMeetingBuilder.buildParticipant(participant, List.of()))
                .build());

        return getDaily(sessionId);
    }

    @Override
    public DailyDTO updateSessionStatus(
            Integer sessionId,
            SessionStatusUpdateDTO request) {

        Session session = getSession(sessionId);
        validateDailySession(session);
        Utilisateur utilisateur = authenticatedUserService.getCurrentUser();
        requireWorkspaceMembership(session.getEspace().getId());

        if (session.getStatus() == StatutSession.TERMINEE) {
            throw new ConflictException(
                    "Une Daily terminée ne peut pas être rouverte."
            );
        }

        if (request == null || request.getStatut() == null) {

            throw new BadRequestException(
                    "Le statut est obligatoire."
            );
        }

        if (request.getStatut() == StatutSession.TERMINEE) {

            Appartenance appartenance =
                    appartenanceRepository
                            .findByUtilisateurIdAndEspaceId(
                                    utilisateur.getId(),
                                    session.getEspace().getId()
                            )
                            .orElseThrow(() ->
                                    new ForbiddenException(
                                            "L'utilisateur n'est pas membre de ce workspace."
                                    )
                            );

            if (appartenance.getRoleAttribue()
                    != RoleEspace.SCRUM_MASTER) {

                throw new ForbiddenException(
                        "Seul le SCRUM_MASTER peut terminer la Daily."
                );
            }

        } else {

            ParticipantSession participant =
                    participantSessionRepository
                            .findBySessionIdAndUtilisateurId(
                                    sessionId,
                                    utilisateur.getId()
                            )
                            .orElseThrow(() ->
                                    new ForbiddenException(
                                            "L'utilisateur ne participe pas à cette Daily."
                                    )
                            );

            validateActiveParticipant(participant);

            if (participant.getRoleSession()
                    != RoleSession.ANIMATEUR) {

                throw new ForbiddenException(
                        "Seul l'ANIMATEUR peut modifier le statut de la Daily."
                );
            }
        }

        session.setStatus(request.getStatut());

        if (request.getStatut()
                == StatutSession.TERMINEE) {

            session.setTermineA(LocalDateTime.now());
        }

        sessionRepository.save(session);
        if (request.getStatut() == StatutSession.TERMINEE) {
            dailyNotificationService.notifierFinDaily(session);
        }

        DailyWebSocketEventDTO event =
                DailyWebSocketEventDTO.builder()
                        .event(DailyEventType.SESSION_STATUS_CHANGED)
                        .sessionId(sessionId)
                        .session(
                                dailyMeetingBuilder.buildSession(session)
                        )
                        .build();

        dailyWebSocketPublisher.publish(
                sessionId,
                event
        );

        dailyWebSocketPublisher.publishToWorkspace(
                session.getEspace().getId(),
                event
        );

        return getDaily(sessionId);
    }

    private void requireWorkspaceMembership(Integer espaceId) {
        Utilisateur utilisateur = authenticatedUserService.getCurrentUser();
        appartenanceRepository.findByUtilisateurIdAndEspaceId(
                        utilisateur.getId(), espaceId)
                .orElseThrow(() -> new ForbiddenException(
                        "Vous n'êtes pas membre de ce workspace."));
    }

    private Session getSession(Integer sessionId) {

        return sessionRepository.findById(sessionId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Session introuvable : " + sessionId
                        )
                );
    }

    private void validateDailySession(Session session) {

        if (session.getTypeSession() == null
                || session.getTypeSession().getCode()
                != TypeSessionCode.DAILY) {

            throw new BadRequestException(
                    "Cette session n'est pas une Daily."
            );
        }
    }

    private void validateActiveDaily(Session session) {

        validateDailySession(session);

        if (session.getStatus()
                != StatutSession.ACTIVE) {

            throw new BadRequestException(
                    "La Daily n'est pas active."
            );
        }
    }

    private void validateActiveParticipant(
            ParticipantSession participant) {

        if (!Boolean.TRUE.equals(participant.getActif())) {

            throw new ForbiddenException(
                    "Le participant a quitté cette Daily."
            );
        }
    }

    private void validateCanWrite(
            ParticipantSession participant) {

        if (participant.getRoleSession()
                == RoleSession.OBSERVATEUR) {

            throw new ForbiddenException(
                    "Un observateur ne peut pas modifier le contenu de la Daily."
            );
        }
    }

    private ParticipantSession lockContributionOwner(
            Integer sessionId,
            Integer utilisateurId,
            Integer participantId) {

        ParticipantSession participant =
                participantSessionRepository
                        .findForSubmission(participantId, sessionId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Participant introuvable dans cette Daily."
                                )
                        );

        if (participant.getUtilisateur() == null
                || !Objects.equals(
                participant.getUtilisateur().getId(),
                utilisateurId)) {

            throw new ForbiddenException(
                    "Ce participant ne correspond pas à l'utilisateur."
            );
        }

        validateActiveParticipant(participant);
        validateCanWrite(participant);

        return participant;
    }

    private ParticipantSession lockWritingParticipant(
            Integer sessionId, Integer utilisateurId, Integer participantId) {
        ParticipantSession participant = participantSessionRepository
                .findForSubmission(participantId, sessionId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Participant introuvable dans cette Daily."));

        if (participant.getUtilisateur() == null
                || !Objects.equals(participant.getUtilisateur().getId(), utilisateurId)) {
            throw new ForbiddenException("Ce participant ne correspond pas à l'utilisateur.");
        }
        validateActiveParticipant(participant);
        validateCanWrite(participant);
        if (Boolean.TRUE.equals(participant.getSoumise())) {
            throw new ConflictException("Vous avez déjà finalisé votre contribution.");
        }
        return participant;
    }

    private SprintUserStory lockAndValidateStory(Session session, Integer storyId) {
        SprintUserStory story = sprintUserStoryRepository.findByIdForReservation(storyId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User Story introuvable : " + storyId));
        if (session.getSprint() == null || story.getSprint() == null
                || !Objects.equals(story.getSprint().getId(), session.getSprint().getId())) {
            throw new BadRequestException(
                    "Cette User Story n'appartient pas au sprint de cette Daily.");
        }
        return story;
    }

    private void requireOwnedActiveReservation(
            Integer sessionId, Integer storyId, ParticipantSession participant) {
        DailyStoryReservation reservation = reservationRepository
                .findBySessionIdAndSprintUserStoryId(sessionId, storyId)
                .orElseThrow(() -> new ConflictException(
                        "Vous devez réserver la User Story " + storyId + " avant de la modifier."));
        if (!Objects.equals(reservation.getParticipantSession().getId(), participant.getId())) {
            throw new ConflictException(
                    "La User Story " + storyId + " est réservée par un autre participant.");
        }
        if (!reservation.getExpiresAt().isAfter(LocalDateTime.now())) {
            throw new ConflictException(
                    "La réservation de la User Story " + storyId + " a expiré.");
        }
    }

    @Override
    public DailyDTO submitDaily(
            Integer sessionId,
            DailySubmissionRequestDTO request) {

        Session session = getSession(sessionId);
        validateActiveDaily(session);

        if (request == null || request.getParticipantSessionId() == null) {
            throw new BadRequestException("participantSessionId est obligatoire.");
        }
        Utilisateur utilisateur = authenticatedUserService.getCurrentUser();
        requireWorkspaceMembership(session.getEspace().getId());

        if (request.getContents() == null
                || request.getContents().isEmpty()) {

            throw new BadRequestException(
                    "La soumission doit contenir au moins une contribution."
            );
        }

        ParticipantSession participant =
                participantSessionRepository
                        .findForSubmission(
                                request.getParticipantSessionId(),
                                sessionId
                        )
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Participant introuvable dans cette Daily."
                                )
                        );

        if (participant.getUtilisateur() == null
                || !participant.getUtilisateur().getId()
                .equals(utilisateur.getId())) {

            throw new ForbiddenException(
                    "Ce participant ne correspond pas à l'utilisateur."
            );
        }

        validateActiveParticipant(participant);
        validateCanWrite(participant);

        if (Boolean.TRUE.equals(participant.getSoumise())) {
            throw new ConflictException(
                    "Vous avez déjà soumis votre contribution pour cette Daily."
            );
        }
        for (DailySubmissionContentDTO item : request.getContents()) {

            if (item == null
                    || item.getType() == null
                    || item.getDescription() == null
                    || item.getDescription().isBlank()) {

                throw new BadRequestException(
                        "Chaque contribution doit avoir un type et une description."
                );
            }
        }
        List<Integer> storyIds = request.getContents()
                .stream()
                .map(DailySubmissionContentDTO::getSprintUserStoryId)
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .toList();

        java.util.Map<Integer, SprintUserStory> stories =
                new java.util.HashMap<>();

        for (Integer storyId : storyIds) {

            SprintUserStory story =
                    sprintUserStoryRepository
                            .findByIdForReservation(storyId)
                            .orElseThrow(() ->
                                    new ResourceNotFoundException(
                                            "User Story introuvable : " + storyId
                                    )
                            );

            if (session.getSprint() == null
                    || story.getSprint() == null
                    || !story.getSprint().getId()
                    .equals(session.getSprint().getId())) {

                throw new BadRequestException(
                        "Une User Story n'appartient pas au sprint de cette Daily."
                );
            }
            var reservation = reservationRepository
                    .findBySessionIdAndSprintUserStoryId(
                            sessionId,
                            storyId
                    )
                    .orElseThrow(() ->
                            new ConflictException(
                                    "Vous devez réserver la User Story "
                                            + storyId
                                            + " avant de la soumettre."
                            )
                    );

            if (!reservation.getParticipantSession().getId()
                    .equals(participant.getId())) {

                throw new ConflictException(
                        "La User Story " + storyId
                                + " est réservée par un autre participant."
                );
            }
            if (!reservation.getExpiresAt()
                    .isAfter(LocalDateTime.now())) {

                throw new ConflictException(
                        "La réservation de la User Story "
                                + storyId
                                + " a expiré. Veuillez la réserver à nouveau."
                );
            }

            stories.put(storyId, story);
        }
        List<DailyContent> contents = new java.util.ArrayList<>();

        for (DailySubmissionContentDTO item : request.getContents()) {

            DailyContent content = DailyContent.builder()
                    .contenu(item.getDescription().trim())
                    .typeContenu(item.getType())
                    .session(session)
                    .participantSession(participant)
                    .sprintUserStory(
                            stories.get(item.getSprintUserStoryId())
                    )
                    .build();

            contents.add(content);
        }
        List<DailyContent> savedContents =
                dailyContentRepository.saveAllAndFlush(contents);

        participant.setSoumise(true);
        participant.setSoumise_a(LocalDateTime.now());

        participantSessionRepository.saveAndFlush(participant);
        for (DailyContent content : savedContents) {

            DailyWebSocketEventDTO contentEvent =
                    DailyWebSocketEventDTO.builder()
                            .event(DailyEventType.CONTENT_ADDED)
                            .sessionId(sessionId)
                            .content(
                                    dailyMeetingBuilder.buildContent(content)
                            )
                            .build();

            dailyWebSocketPublisher.publish(
                    sessionId,
                    contentEvent
            );
        }
        DailyWebSocketEventDTO submissionEvent =
                DailyWebSocketEventDTO.builder()
                        .event(DailyEventType.SUBMISSION_COMPLETED)
                        .sessionId(sessionId)
                        .participant(
                                dailyMeetingBuilder.buildParticipant(
                                        participant,
                                        savedContents
                                )
                        )
                        .build();

        dailyWebSocketPublisher.publish(
                sessionId,
                submissionEvent
        );

        return getDaily(sessionId);
    }

}

