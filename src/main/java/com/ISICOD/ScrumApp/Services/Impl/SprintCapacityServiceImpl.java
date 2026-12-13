
package com.ISICOD.ScrumApp.Services.Impl;

import com.ISICOD.ScrumApp.Entities.Sprint;
import com.ISICOD.ScrumApp.Enums.StatutSprint;
import com.ISICOD.ScrumApp.Repositories.AppartenanceRepository;
import com.ISICOD.ScrumApp.Repositories.EspaceRepository;
import com.ISICOD.ScrumApp.Repositories.SprintRepository;
import com.ISICOD.ScrumApp.Services.SprintCapacityService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SprintCapacityServiceImpl implements SprintCapacityService {

    private final SprintRepository sprintRepository;
    private final AppartenanceRepository appartenanceRepository;
    private final EspaceRepository espaceRepository;

    @Override
    @Transactional(readOnly = true)
    public int calculerCapacite(Integer espaceId, int dureeJours) {

        if (dureeJours < 7) {
            throw new IllegalArgumentException(
                    "La durée minimale d'un sprint est de 7 jours ouvrés"
            );
        }

        long nombreMembres =
                appartenanceRepository.countByEspaceId(espaceId);

        return Math.toIntExact(
                Math.multiplyExact(nombreMembres, (long) dureeJours)
        );
    }

    @Override
    @Transactional
    public void recalculerCapacitesEspace(Integer espaceId) {

        espaceRepository.findByIdForUpdate(espaceId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Espace introuvable : " + espaceId
                ));

        long nombreMembres =
                appartenanceRepository.countByEspaceId(espaceId);

        List<Sprint> sprints = sprintRepository
                .findByEspaceIdAndStatutIn(
                        espaceId,
                        List.of(
                                StatutSprint.PLANIFIE,
                                StatutSprint.ACTIF
                        )
                );

        for (Sprint sprint : sprints) {

            if (sprint.getStatut() == StatutSprint.PLANIFIE) {
                sprint.setCapaciteMax(null);
                continue;
            }

            Integer dureeJours = sprint.getDureeJours();

            if (dureeJours == null) {

                if (sprint.getCommFinanceDeDate() == null
                        || sprint.getTermineA() == null) {
                    throw new IllegalStateException(
                            "Dates manquantes pour le sprint actif : "
                                    + sprint.getId()
                    );
                }

                dureeJours = SprintWorkingDays.compterJoursOuvrables(
                        sprint.getCommFinanceDeDate(),
                        sprint.getTermineA()
                );

                if (dureeJours < 7) {
                    throw new IllegalStateException(
                            "Durée invalide pour le sprint actif : "
                                    + sprint.getId()
                    );
                }

                sprint.setDureeJours(dureeJours);
            }

            if (dureeJours < 7) {
                throw new IllegalStateException(
                        "Durée invalide pour le sprint actif : "
                                + sprint.getId()
                );
            }

            int capacite = Math.toIntExact(
                    Math.multiplyExact(
                            nombreMembres,
                            (long) dureeJours
                    )
            );

            sprint.setCapaciteMax(capacite);
        }

        sprintRepository.saveAll(sprints);
    }
}
