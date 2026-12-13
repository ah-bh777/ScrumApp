package com.ISICOD.ScrumApp.DTOs.Invitation;

import com.ISICOD.ScrumApp.Enums.RoleEspace;

public record CreateInvitationRequest(
        String email,
        RoleEspace role
) {
}