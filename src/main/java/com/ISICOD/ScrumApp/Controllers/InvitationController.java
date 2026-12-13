
package com.ISICOD.ScrumApp.Controllers;

import com.ISICOD.ScrumApp.DTOs.Invitation.AcceptInvitationRequest;
import com.ISICOD.ScrumApp.DTOs.Invitation.PendingInvitationResponse;
import com.ISICOD.ScrumApp.Services.InvitationService;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;


@RestController
@RequestMapping("/api/invitations")
@RequiredArgsConstructor
public class InvitationController {

    private final InvitationService invitationService;

    // ==========================================
    // ACCEPT INVITATION
    // ==========================================

    @PostMapping("/{id}/accept")
    public ResponseEntity<Void> accepterInvitation(
            @PathVariable Integer id
    ) {
        invitationService.accepterInvitation(id);
        return ResponseEntity.noContent().build();
    }

    // ==========================================
    // DECLINE INVITATION
    // ==========================================

    @PostMapping("/{id}/decline")
    public ResponseEntity<Void> refuserInvitation(
            @PathVariable Integer id
    ) {
        invitationService.refuserInvitation(id);
        return ResponseEntity.noContent().build();
    }


    @GetMapping("/me/invitations")
    public ResponseEntity<List<PendingInvitationResponse>> getMyInvitations() {
        return ResponseEntity.ok(
                invitationService.getPendingInvitations()
        );
    }
}
