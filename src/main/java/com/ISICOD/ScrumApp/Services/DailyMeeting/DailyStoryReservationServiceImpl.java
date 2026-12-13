package com.ISICOD.ScrumApp.Services.DailyMeeting;

import com.ISICOD.ScrumApp.DTOs.DailyMeeting.*;
import com.ISICOD.ScrumApp.Entities.*;
import com.ISICOD.ScrumApp.Enums.*;
import com.ISICOD.ScrumApp.Exceptions.*;
import com.ISICOD.ScrumApp.Repositories.*;
import com.ISICOD.ScrumApp.Services.AuthenticatedUserService;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class DailyStoryReservationServiceImpl
        implements DailyStoryReservationService {

    private final DailyStoryReservationRepository reservationRepository;
    private final SessionRepository sessionRepository;
    private final ParticipantSessionRepository participantSessionRepository;
    private final SprintUserStoryRepository sprintUserStoryRepository;
    private final DailyWebSocketPublisher dailyWebSocketPublisher;
    private final AuthenticatedUserService authenticatedUserService;

    private static final int RESERVATION_MINUTES = 60;

    @Override
    public DailyStoryReservationDTO reserveStory(
            Integer sessionId,
            DailyStoryReservationRequestDTO request) {

        validateRequest(request);

        Utilisateur authenticatedUser = authenticatedUserService.getCurrentUser();

        Session session = getActiveDaily(sessionId);

        ParticipantSession participant =
                getValidParticipant(
                        sessionId,
                        request.getParticipantSessionId(),
                        authenticatedUser.getId()
                );

        SprintUserStory story =
                getValidStory(session, request.getSprintUserStoryId());

        LocalDateTime now = LocalDateTime.now();

        DailyStoryReservation existing =
                reservationRepository
                        .findBySessionIdAndSprintUserStoryId(
                                sessionId,
                                story.getId()
                        )
                        .orElse(null);

        if (existing != null) {

            validateReservationNotSubmitted(existing);

            if (existing.getExpiresAt().isAfter(now)
                    && existing.getParticipantSession().getId()
                    .equals(participant.getId())) {

                return toDTO(existing);
            }

            if (existing.getExpiresAt().isAfter(now)) {

                throw new ConflictException(
                        "Cette User Story est déjà réservée par un autre participant."
                );
            }

            existing.setParticipantSession(participant);
            existing.setReservedAt(now);
            existing.setExpiresAt(
                    now.plusMinutes(RESERVATION_MINUTES)
            );

            DailyStoryReservation saved =
                    reservationRepository.saveAndFlush(existing);

            DailyStoryReservationDTO dto = toDTO(saved);

            publishReservationEvent(
                    sessionId,
                    DailyEventType.STORY_RESERVED,
                    dto
            );

            return dto;
        }

        DailyStoryReservation reservation =
                DailyStoryReservation.builder()
                        .session(session)
                        .sprintUserStory(story)
                        .participantSession(participant)
                        .reservedAt(now)
                        .expiresAt(
                                now.plusMinutes(RESERVATION_MINUTES)
                        )
                        .build();

        DailyStoryReservation saved =
                reservationRepository.saveAndFlush(reservation);

        DailyStoryReservationDTO dto = toDTO(saved);

        publishReservationEvent(
                sessionId,
                DailyEventType.STORY_RESERVED,
                dto
        );

        return dto;
    }

    @Override
    public void releaseStory(
            Integer sessionId,
            DailyStoryReservationRequestDTO request) {

        validateRequest(request);

        Utilisateur authenticatedUser = authenticatedUserService.getCurrentUser();

        Session session = getActiveDaily(sessionId);

        ParticipantSession participant =
                getValidParticipant(
                        sessionId,
                        request.getParticipantSessionId(),
                        authenticatedUser.getId()
                );

        getValidStory(session, request.getSprintUserStoryId());

        DailyStoryReservation reservation =
                reservationRepository
                        .findBySessionIdAndSprintUserStoryId(
                                sessionId,
                                request.getSprintUserStoryId()
                        )
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Aucune réservation trouvée pour cette User Story."
                                )
                        );

        if (!reservation.getParticipantSession().getId()
                .equals(participant.getId())) {

            throw new ForbiddenException(
                    "Vous ne pouvez libérer que vos propres réservations."
            );
        }

        validateReservationNotSubmitted(reservation);

        DailyStoryReservationDTO dto = toDTO(reservation);

        reservationRepository.delete(reservation);
        reservationRepository.flush();

        publishReservationEvent(
                sessionId,
                DailyEventType.STORY_RELEASED,
                dto
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<DailyStoryReservationDTO> getReservations(
            Integer sessionId) {

        Utilisateur authenticatedUser = authenticatedUserService.getCurrentUser();

        Session session = getActiveDaily(sessionId);

        boolean belongsToDaily =
                participantSessionRepository
                        .findBySessionIdAndUtilisateurId(
                                sessionId,
                                authenticatedUser.getId()
                        )
                        .isPresent();

        if (!belongsToDaily) {
            throw new ForbiddenException(
                    "Vous ne participez pas à cette Daily."
            );
        }

        LocalDateTime now = LocalDateTime.now();

        return reservationRepository.findBySessionId(sessionId)
                .stream()
                .filter(reservation ->
                        Boolean.TRUE.equals(
                                reservation.getParticipantSession().getSoumise()
                        )
                                || reservation.getExpiresAt().isAfter(now)
                )
                .map(this::toDTO)
                .toList();
    }

    private void validateReservationNotSubmitted(
            DailyStoryReservation reservation) {

        if (Boolean.TRUE.equals(
                reservation.getParticipantSession().getSoumise())) {

            throw new ConflictException(
                    "Cette User Story appartient à une contribution déjà soumise."
            );
        }
    }

    private void validateRequest(
            DailyStoryReservationRequestDTO request) {

        if (request == null
                || request.getParticipantSessionId() == null
                || request.getSprintUserStoryId() == null) {

            throw new BadRequestException(
                    "participantSessionId et sprintUserStoryId sont obligatoires."
            );
        }
    }

    private Session getActiveDaily(Integer sessionId) {

        Session session = sessionRepository.findById(sessionId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Daily introuvable : " + sessionId
                        )
                );

        if (session.getTypeSession() == null
                || session.getTypeSession().getCode()
                != TypeSessionCode.DAILY) {

            throw new BadRequestException(
                    "Cette session n'est pas une Daily."
            );
        }

        if (session.getStatus() != StatutSession.ACTIVE) {

            throw new ConflictException(
                    "La Daily n'est plus active."
            );
        }

        return session;
    }

    private ParticipantSession getValidParticipant(
            Integer sessionId,
            Integer participantSessionId,
            Integer authenticatedUtilisateurId) {

        ParticipantSession participant =
                participantSessionRepository
                        .findForSubmission(
                                participantSessionId,
                                sessionId
                        )
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Participant introuvable dans cette Daily."
                                )
                        );

        if (participant.getUtilisateur() == null
                || !participant.getUtilisateur().getId()
                .equals(authenticatedUtilisateurId)) {

            throw new ForbiddenException(
                    "Ce participant ne correspond pas à l'utilisateur authentifié."
            );
        }

        if (!Boolean.TRUE.equals(participant.getActif())) {

            throw new ForbiddenException(
                    "Le participant n'est pas actif dans cette Daily."
            );
        }

        if (participant.getRoleSession() == RoleSession.OBSERVATEUR) {

            throw new ForbiddenException(
                    "Un observateur ne peut pas réserver de User Story."
            );
        }

        if (Boolean.TRUE.equals(participant.getSoumise())) {

            throw new ConflictException(
                    "Vous avez déjà finalisé votre contribution."
            );
        }

        return participant;
    }

    private SprintUserStory getValidStory(
            Session session,
            Integer sprintUserStoryId) {

        SprintUserStory story =
                sprintUserStoryRepository
                        .findByIdForReservation(sprintUserStoryId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "User Story introuvable : "
                                                + sprintUserStoryId
                                )
                        );

        if (session.getSprint() == null
                || story.getSprint() == null
                || !story.getSprint().getId()
                .equals(session.getSprint().getId())) {

            throw new BadRequestException(
                    "Cette User Story n'appartient pas au sprint de la Daily."
            );
        }

        return story;
    }

    private DailyStoryReservationDTO toDTO(
            DailyStoryReservation reservation) {

        return DailyStoryReservationDTO.builder()
                .reservationId(reservation.getId())
                .sessionId(reservation.getSession().getId())
                .sprintUserStoryId(
                        reservation.getSprintUserStory().getId()
                )
                .participantSessionId(
                        reservation.getParticipantSession().getId()
                )
                .utilisateurId(
                        reservation.getParticipantSession()
                                .getUtilisateur() != null
                                ? reservation.getParticipantSession()
                                .getUtilisateur().getId()
                                : null
                )
                .reservedAt(reservation.getReservedAt())
                .expiresAt(reservation.getExpiresAt())
                .build();
    }

    private void publishReservationEvent(
            Integer sessionId,
            DailyEventType eventType,
            DailyStoryReservationDTO reservationDTO) {

        DailyWebSocketEventDTO event =
                DailyWebSocketEventDTO.builder()
                        .event(eventType)
                        .sessionId(sessionId)
                        .reservation(reservationDTO)
                        .build();

        dailyWebSocketPublisher.publish(sessionId, event);
    }
}