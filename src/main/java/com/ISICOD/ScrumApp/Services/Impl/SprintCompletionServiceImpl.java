
package com.ISICOD.ScrumApp.Services.Impl;

import com.ISICOD.ScrumApp.Entities.Sprint;
import com.ISICOD.ScrumApp.Enums.StatutSession;
import com.ISICOD.ScrumApp.Enums.StatutSprint;
import com.ISICOD.ScrumApp.Repositories.EspaceRepository;
import com.ISICOD.ScrumApp.Repositories.SessionRepository;
import com.ISICOD.ScrumApp.Repositories.SprintRepository;
import com.ISICOD.ScrumApp.Services.SprintCompletionService;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SprintCompletionServiceImpl implements SprintCompletionService {

    private final SprintRepository sprintRepository;
    private final EspaceRepository espaceRepository;
    private final SessionRepository sessionRepository;
    private final SprintNotificationServiceImpl sprintNotificationService;
    private final EntityManager entityManager;

    @Override
    @Transactional
    public Sprint complete(Integer sprintId) {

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

        if (sprint.getStatut() != StatutSprint.ACTIF) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Seul un sprint actif peut être terminé"
            );
        }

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
                    "Impossible de terminer ce sprint : une cérémonie est encore en cours"
            );
        }

        sprint.setStatut(StatutSprint.TERMINE);

        Sprint savedSprint = sprintRepository.saveAndFlush(sprint);

        sprintNotificationService.notifierChangementStatut(savedSprint);

        return savedSprint;
    }
}
