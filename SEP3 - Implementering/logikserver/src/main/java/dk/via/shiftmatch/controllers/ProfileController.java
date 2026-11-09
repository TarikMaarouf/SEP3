package dk.via.shiftmatch.controllers;

import dk.via.shiftmatch.dto.ProfileDtos;
import dk.via.shiftmatch.entities.Role;
import dk.via.shiftmatch.security.AuthInterceptor;
import dk.via.shiftmatch.security.AuthUser;
import dk.via.shiftmatch.security.RequireRole;
import dk.via.shiftmatch.services.ProfileService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

// UC-3: the substitute's own profile
@RestController
@RequestMapping("/api/profile")
@RequireRole(Role.SUBSTITUTE)
public class ProfileController {
    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    public ProfileDtos.Profile getProfile(@RequestAttribute(AuthInterceptor.USER) AuthUser user) {
        return profileService.getProfile(user.id());
    }

    @PostMapping("/competences")
    public ResponseEntity<ProfileDtos.Competence> addCompetence(@RequestAttribute(AuthInterceptor.USER) AuthUser user,
                                                                @RequestBody ProfileDtos.Competence body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(profileService.addCompetence(user.id(), body.name()));
    }

    @DeleteMapping("/competences/{id}")
    public ResponseEntity<Void> removeCompetence(@RequestAttribute(AuthInterceptor.USER) AuthUser user, @PathVariable long id) {
        profileService.removeCompetence(user.id(), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/availability")
    public ResponseEntity<ProfileDtos.TimeRange> addAvailability(@RequestAttribute(AuthInterceptor.USER) AuthUser user,
                                                                 @RequestBody ProfileDtos.TimeRange body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(profileService.addAvailability(user.id(), body.start(), body.end()));
    }

    @DeleteMapping("/availability/{id}")
    public ResponseEntity<Void> removeAvailability(@RequestAttribute(AuthInterceptor.USER) AuthUser user, @PathVariable long id) {
        profileService.removeAvailability(user.id(), id);
        return ResponseEntity.noContent().build();
    }
}
