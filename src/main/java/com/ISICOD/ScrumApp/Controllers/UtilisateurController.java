package com.ISICOD.ScrumApp.Controllers;


import com.ISICOD.ScrumApp.DTOs.Utilisateur.*;
import com.ISICOD.ScrumApp.Entities.Utilisateur;
import com.ISICOD.ScrumApp.Services.AuthenticatedUserService;
import com.ISICOD.ScrumApp.Services.ProfileService;
import com.ISICOD.ScrumApp.Services.UtilisateurService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;import com.ISICOD.ScrumApp.DTOs.Invitation.PendingInvitationResponse;
import com.ISICOD.ScrumApp.Services.InvitationService;import com.ISICOD.ScrumApp.Services.ProfileService;
import com.ISICOD.ScrumApp.DTOs.Profile.ProfileDTO;

@RestController
@RequestMapping("/api/utilisateurs")
@RequiredArgsConstructor
public class UtilisateurController {

    private final UtilisateurService utilisateurService;
    private final InvitationService invitationService;
    private final AuthenticatedUserService authenticatedUserService;

    @PostMapping
    public ResponseEntity<Utilisateur> createUtilisateur(
            @RequestBody Utilisateur utilisateur) {

        return ResponseEntity.ok(
                utilisateurService.createUtilisateur(utilisateur)
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getUtilisateurById(
            @PathVariable Integer id) {

        return utilisateurService.getUtilisateurById(id)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> {
                    Map<String,Object> error = new HashMap<>();
                    error.put("message" , "alex");
                    error.put("id" , id);

                    return ResponseEntity.status(HttpStatus.NOT_FOUND)
                            .body(error);
                });
    }

    @GetMapping
    public ResponseEntity<List<Utilisateur>> getAllUtilisateurs() {

        return ResponseEntity.ok(
                utilisateurService.getAllUtilisateurs()
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<Utilisateur> updateUtilisateur(
            @PathVariable Integer id,
            @RequestBody Utilisateur utilisateur) {

        return ResponseEntity.ok(
                utilisateurService.updateUtilisateur(id, utilisateur)
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUtilisateur(
            @PathVariable Integer id) {

        utilisateurService.deleteUtilisateur(id);

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/Espaces")
    public ResponseEntity<List<UtilisateurEspaceDTO>> getEspaces(@PathVariable Integer id){
        return ResponseEntity.ok(utilisateurService.getUtilisateursEspace(id));
    }


    @GetMapping("/me/invitations")
    public ResponseEntity<List<PendingInvitationResponse>> getMyInvitations() {
        return ResponseEntity.ok(
                invitationService.getPendingInvitations()
        );
    }

    @GetMapping("/me/notifications")
    public ResponseEntity<List<UtilisateurNotificationDTO>> getMyNotifications() {

        return ResponseEntity.ok(
                utilisateurService.getMyNotifications()
        );
    }

    @GetMapping("/{id}/sessions")
    public ResponseEntity<List<UtilisateurSessionDTO>>
    getSessionsByUtilisateur(
            @PathVariable Integer id){

        return ResponseEntity.ok(
                utilisateurService
                        .getSessionsByUtilisateur(id)
        );
    }

    @GetMapping("/{id}/daily-contents")
    public ResponseEntity<List<UtilisateurDailyContentDTO>>
    getDailyContentsByUtilisateur(
            @PathVariable Integer id){

        return ResponseEntity.ok(
                utilisateurService.getDailyContentsByUtilisateur(id)
        );
    }

    @GetMapping("/{id}/retro")
    public ResponseEntity<UtilisateurRetroDTO> getRetroByUtilisateur(
            @PathVariable Integer id) {

        return ResponseEntity.ok(
                utilisateurService.getRetroByUtilisateur(id)
        );
    }

    @GetMapping("/{id}/poker")
    public ResponseEntity<UtilisateurPokerDTO> getPokerByUtilisateur(
            @PathVariable Integer id) {

        return ResponseEntity.ok(
                utilisateurService.getPokerByUtilisateur(id)
        );
    }

    @GetMapping("/me")
    public ResponseEntity<CurrentUserDTO> getCurrentUser() {

        Utilisateur utilisateur = authenticatedUserService.getCurrentUser();

        CurrentUserDTO response = new CurrentUserDTO(
                utilisateur.getId(),
                utilisateur.getNom(),
                utilisateur.getPrenom(),
                utilisateur.getEmail()
        );

        return ResponseEntity.ok(response);
    }



    @PutMapping("/me/profile")
    public ResponseEntity<CurrentUserDTO> updateMyProfile(
            @Valid @RequestBody UpdateMyProfileRequest request) {

        return ResponseEntity.ok(
                utilisateurService.updateMyProfile(request)
        );
    }



    @GetMapping("/me/profile")
    public ResponseEntity<MyProfileDTO> getMyProfile() {

        Utilisateur utilisateur = authenticatedUserService.getCurrentUser();

        MyProfileDTO response = new MyProfileDTO(
                utilisateur.getId(),
                utilisateur.getNom(),
                utilisateur.getPrenom(),
                utilisateur.getEmail(),
                utilisateur.getTelephone(),
                utilisateur.getCreeA()
        );

        return ResponseEntity.ok(response);
    }

}