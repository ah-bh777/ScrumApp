
package com.ISICOD.ScrumApp.Services.Impl;

import com.ISICOD.ScrumApp.DTOs.UserStory.UserStoryCreateDTO;
import com.ISICOD.ScrumApp.DTOs.UserStory.UserStoryResponseDTO;
import com.ISICOD.ScrumApp.DTOs.UserStory.UserStoryUpdateDTO;
import com.ISICOD.ScrumApp.Entities.ProductBacklog;
import com.ISICOD.ScrumApp.Entities.UserStory;
import com.ISICOD.ScrumApp.Repositories.ProductBacklogRepository;
import com.ISICOD.ScrumApp.Repositories.UserStoryRepository;
import com.ISICOD.ScrumApp.Services.UserStoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UserStoryServiceImpl implements UserStoryService {

    private final UserStoryRepository userStoryRepository;
    private final ProductBacklogRepository productBacklogRepository;
    private final UserStoryAuthorizationServiceImpl authorizationService;

    @Override
    @Transactional
    public UserStory createUserStory(UserStory userStory) {

        if (userStory == null
                || userStory.getTitre() == null
                || userStory.getTitre().isBlank()
                || userStory.getPriorite() == null
                || userStory.getProductBacklog() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Données de User Story invalides"
            );
        }

        if (userStory.getStoryPoints() != null
                && userStory.getStoryPoints() < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Les story points ne peuvent pas être négatifs"
            );
        }

        userStory.setTitre(userStory.getTitre().trim());
        userStory.setCreeA(LocalDateTime.now());

        return userStoryRepository.save(userStory);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UserStory> getUserStoryById(Integer id) {
        return userStoryRepository.findById(id);
    }

    @Override
    @Transactional
    public UserStory updateUserStory(Integer id, UserStory userStory) {

        UserStory existing = findUserStoryOrThrow(id);

        if (userStory == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Le corps de la requête est obligatoire"
            );
        }

        if (userStory.getTitre() != null) {
            if (userStory.getTitre().isBlank()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Le titre ne peut pas être vide"
                );
            }

            existing.setTitre(userStory.getTitre().trim());
        }

        if (userStory.getDescription() != null) {
            existing.setDescription(userStory.getDescription());
        }

        if (userStory.getPriorite() != null) {
            existing.setPriorite(userStory.getPriorite());
        }

        if (userStory.getStoryPoints() != null) {
            if (userStory.getStoryPoints() < 0) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Les story points ne peuvent pas être négatifs"
                );
            }

            existing.setStoryPoints(userStory.getStoryPoints());
        }

        return userStoryRepository.save(existing);
    }

    @Override
    @Transactional
    public void deleteUserStory(Integer id) {

        UserStory userStory = findUserStoryOrThrow(id);

        Integer espaceId = userStory
                .getProductBacklog()
                .getEspace()
                .getId();

        authorizationService.verifierDroitModification(espaceId);

        if (userStory.getSprintUserStories() != null
                && !userStory.getSprintUserStories().isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cette User Story ne peut pas être supprimée car elle est associée à un sprint"
            );
        }

        userStoryRepository.delete(userStory);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserStoryResponseDTO> getUserStoriesByEspace(Integer espaceId) {

        authorizationService.verifierDroitLecture(espaceId);

        productBacklogRepository.findByEspaceId(espaceId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product Backlog introuvable pour l'espace : " + espaceId
                ));

        return userStoryRepository.findByProductBacklogEspaceId(espaceId)
                .stream()
                .map(this::toResponseDTO)
                .toList();
    }

    @Override
    @Transactional
    public UserStoryResponseDTO createUserStoryInEspace(
            Integer espaceId,
            UserStoryCreateDTO request
    ) {

        authorizationService.verifierDroitModification(espaceId);

        ProductBacklog productBacklog = productBacklogRepository.findByEspaceId(espaceId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product Backlog introuvable pour l'espace : " + espaceId
                ));

        if (request == null
                || request.titre() == null
                || request.titre().isBlank()
                || request.priorite() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Le titre et la priorité sont obligatoires"
            );
        }

        if (request.storyPoints() != null
                && request.storyPoints() < 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Les story points ne peuvent pas être négatifs"
            );
        }

        UserStory userStory = UserStory.builder()
                .titre(request.titre().trim())
                .description(request.description())
                .priorite(request.priorite())
                .storyPoints(request.storyPoints())
                .creeA(LocalDateTime.now())
                .productBacklog(productBacklog)
                .build();

        UserStory saved = userStoryRepository.save(userStory);

        return toResponseDTO(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public UserStoryResponseDTO getUserStoryDetails(Integer id) {

        UserStory userStory = findUserStoryOrThrow(id);

        Integer espaceId = userStory
                .getProductBacklog()
                .getEspace()
                .getId();

        authorizationService.verifierDroitLecture(espaceId);

        return toResponseDTO(userStory);
    }

    @Override
    @Transactional
    public UserStoryResponseDTO updateUserStoryDetails(
            Integer id,
            UserStoryUpdateDTO request
    ) {

        UserStory existing = findUserStoryOrThrow(id);

        Integer espaceId = existing
                .getProductBacklog()
                .getEspace()
                .getId();

        authorizationService.verifierDroitModification(espaceId);

        if (request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Le corps de la requête est obligatoire"
            );
        }

        if (request.titre() != null) {
            if (request.titre().isBlank()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Le titre ne peut pas être vide"
                );
            }

            existing.setTitre(request.titre().trim());
        }

        if (request.description() != null) {
            existing.setDescription(request.description());
        }

        if (request.priorite() != null) {
            existing.setPriorite(request.priorite());
        }

        if (request.storyPoints() != null) {
            if (request.storyPoints() < 0) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Les story points ne peuvent pas être négatifs"
                );
            }

            existing.setStoryPoints(request.storyPoints());
        }

        UserStory updated = userStoryRepository.save(existing);

        return toResponseDTO(updated);
    }

    private UserStory findUserStoryOrThrow(Integer id) {
        return userStoryRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "UserStory introuvable avec id : " + id
                ));
    }

    private UserStoryResponseDTO toResponseDTO(UserStory userStory) {
        return new UserStoryResponseDTO(
                userStory.getId(),
                userStory.getTitre(),
                userStory.getDescription(),
                userStory.getPriorite(),
                userStory.getStoryPoints(),
                userStory.getCreeA(),
                userStory.getProductBacklog().getEspace().getId(),
                userStory.getProductBacklog().getId()
        );
    }
}
