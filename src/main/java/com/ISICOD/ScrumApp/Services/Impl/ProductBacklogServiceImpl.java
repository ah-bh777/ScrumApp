package com.ISICOD.ScrumApp.Services.Impl;

import com.ISICOD.ScrumApp.DTOs.Espace.EspaceBacklogDTO;
import com.ISICOD.ScrumApp.Entities.ProductBacklog;
import com.ISICOD.ScrumApp.Repositories.ProductBacklogRepository;
import com.ISICOD.ScrumApp.Services.Builders.EspaceBacklogBuilder;
import com.ISICOD.ScrumApp.Services.ProductBacklogService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;import com.ISICOD.ScrumApp.Entities.Utilisateur;
import com.ISICOD.ScrumApp.Exceptions.ForbiddenException;
import com.ISICOD.ScrumApp.Repositories.AppartenanceRepository;
import com.ISICOD.ScrumApp.Services.AuthenticatedUserService;

@Service
@RequiredArgsConstructor
public class ProductBacklogServiceImpl
        implements ProductBacklogService {

    private final ProductBacklogRepository productBacklogRepository;
    private final EspaceBacklogBuilder espaceBacklogBuilder;
    private final AuthenticatedUserService authenticatedUserService;
    private final AppartenanceRepository appartenanceRepository;


    // ============================================================
    // CREATE
    // ============================================================

    @Override
    public ProductBacklog createProductBacklog(
            ProductBacklog productBacklog
    ) {

        return productBacklogRepository.save(productBacklog);
    }


    // ============================================================
    // GET BY ID
    // ============================================================

    @Override
    @Transactional(readOnly = true)
    public Optional<ProductBacklog> getProductBacklogById(Integer id) {

        Utilisateur utilisateur = authenticatedUserService.getCurrentUser();

        Optional<ProductBacklog> resultat = productBacklogRepository.findById(id);

        if (resultat.isEmpty()) {
            return Optional.empty();
        }

        ProductBacklog productBacklog = resultat.get();

        Integer espaceId = productBacklog.getEspace().getId();

        appartenanceRepository
                .findByUtilisateurIdAndEspaceId(
                        utilisateur.getId(),
                        espaceId
                )
                .orElseThrow(() -> new ForbiddenException(
                        "Vous n'êtes pas autorisé à consulter le Product Backlog de cet espace."
                ));

        return Optional.of(productBacklog);
    }

    // ============================================================
    // GET ALL
    // ============================================================

    @Override
    public List<ProductBacklog> getAllProductBacklogs() {

        return productBacklogRepository.findAll();
    }


    // ============================================================
    // UPDATE
    // ============================================================

    @Override
    public ProductBacklog updateProductBacklog(
            Integer id,
            ProductBacklog productBacklog
    ) {

        ProductBacklog existing =
                productBacklogRepository.findById(id)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "ProductBacklog introuvable avec id : "
                                                + id
                                )
                        );

        if (productBacklog.getCreeA() != null) {

            existing.setCreeA(
                    productBacklog.getCreeA()
            );
        }

        if (productBacklog.getEspace() != null) {

            existing.setEspace(
                    productBacklog.getEspace()
            );
        }

        return productBacklogRepository.save(existing);
    }


    // ============================================================
    // DELETE
    // ============================================================

    @Override
    public void deleteProductBacklog(
            Integer id
    ) {

        ProductBacklog backlog =
                productBacklogRepository.findById(id)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "ProductBacklog introuvable avec id : "
                                                + id
                                )
                        );

        productBacklogRepository.delete(backlog);
    }


    // ============================================================
    // ESPACE BACKLOG
    // ============================================================

    @Override
    @Transactional(readOnly = true)
    public EspaceBacklogDTO getEspaceBacklog(Integer espaceId) {

        Utilisateur utilisateur = authenticatedUserService.getCurrentUser();

        ProductBacklog productBacklog = productBacklogRepository
                .findByEspaceId(espaceId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product Backlog introuvable pour l'espace : " + espaceId
                ));

        appartenanceRepository
                .findByUtilisateurIdAndEspaceId(
                        utilisateur.getId(),
                        espaceId
                )
                .orElseThrow(() -> new ForbiddenException(
                        "Vous n'êtes pas membre de cet espace Scrum."
                ));

        return espaceBacklogBuilder.build(
                productBacklog.getEspace(),
                productBacklog
        );
    }
}