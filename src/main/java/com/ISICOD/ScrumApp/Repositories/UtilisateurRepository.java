package com.ISICOD.ScrumApp.Repositories;

import com.ISICOD.ScrumApp.Entities.Utilisateur;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UtilisateurRepository extends JpaRepository<Utilisateur, Integer> {

    Optional<Utilisateur> findByEmail(String email);

    Optional<Utilisateur> findByKeycloakId(String keycloakId);

}