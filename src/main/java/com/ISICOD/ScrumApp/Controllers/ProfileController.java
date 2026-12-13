
package com.ISICOD.ScrumApp.Controllers;

import com.ISICOD.ScrumApp.DTOs.Profile.ProfileDTO;
import com.ISICOD.ScrumApp.Services.ProfileService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/utilisateurs/me")
@RequiredArgsConstructor
public class ProfileController {

    private final ProfileService profileService;

    @GetMapping("/activity")
    public ResponseEntity<ProfileDTO> getMyActivity() {
        return ResponseEntity.ok(profileService.getMyActivity());
    }
}
