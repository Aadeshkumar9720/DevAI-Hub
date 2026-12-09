package com.devaihub.backend.controller;

import com.devaihub.backend.dto.UserProfileResponse;
import com.devaihub.backend.services.UserProfileService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.devaihub.backend.dto.UpdateUserProfileRequest;
import com.devaihub.backend.dto.ChangePasswordRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/users")
public class UserProfileController {

    private final UserProfileService userProfileService;

    public UserProfileController(
            UserProfileService userProfileService
    ) {
        this.userProfileService = userProfileService;
    }

    @GetMapping("/me")
    public ResponseEntity<UserProfileResponse> getMyProfile() {

        return ResponseEntity.ok(
                userProfileService.getMyProfile()
        );
    }
    @PutMapping("/me")
    public ResponseEntity<UserProfileResponse> updateMyProfile(
            @Valid @RequestBody UpdateUserProfileRequest request
    ) {
        return ResponseEntity.ok(
                userProfileService.updateMyProfile(request)
        );
    }
    @PutMapping("/me/password")
    public ResponseEntity<Void> changePassword(
            @Valid @RequestBody ChangePasswordRequest request
    ) {
        userProfileService.changePassword(request);
        return ResponseEntity.ok().build();
    }
}