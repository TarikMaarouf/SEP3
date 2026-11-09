package dk.via.shiftmatch.controllers;

import dk.via.shiftmatch.dto.ApplicationDtos;
import dk.via.shiftmatch.entities.Role;
import dk.via.shiftmatch.security.AuthInterceptor;
import dk.via.shiftmatch.security.AuthUser;
import dk.via.shiftmatch.security.RequireRole;
import dk.via.shiftmatch.services.ApplicationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

// UC-7, UC-8 and UC-9
@RestController
public class ApplicationController {
    private final ApplicationService applicationService;

    public ApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @RequireRole(Role.SUBSTITUTE)
    @PostMapping("/api/shifts/{id}/applications")
    public ResponseEntity<ApplicationDtos.Application> applyForShift(@RequestAttribute(AuthInterceptor.USER) AuthUser user,
                                                                     @PathVariable long id) {
        return ResponseEntity.status(HttpStatus.CREATED).body(applicationService.applyForShift(user.id(), id));
    }

    @RequireRole(Role.SUBSTITUTE)
    @GetMapping("/api/applications/own")
    public ApplicationDtos.OwnApplications getOwnApplications(@RequestAttribute(AuthInterceptor.USER) AuthUser user) {
        return applicationService.getOwnApplications(user.id());
    }

    @RequireRole(Role.EMPLOYER)
    @GetMapping("/api/shifts/{id}/applications")
    public ApplicationDtos.Applicants getApplicants(@RequestAttribute(AuthInterceptor.USER) AuthUser user, @PathVariable long id) {
        return applicationService.getApplicants(user.id(), id);
    }

    @RequireRole(Role.EMPLOYER)
    @GetMapping("/api/applications/{id}/assessment")
    public ApplicationDtos.Assessment getAssessment(@RequestAttribute(AuthInterceptor.USER) AuthUser user, @PathVariable long id) {
        return applicationService.getAssessment(user.id(), id);
    }

    @RequireRole(Role.EMPLOYER)
    @PostMapping("/api/applications/{id}/approval")
    public ApplicationDtos.Assignment approveApplication(@RequestAttribute(AuthInterceptor.USER) AuthUser user, @PathVariable long id) {
        return applicationService.approveApplication(user.id(), id);
    }

    @RequireRole(Role.EMPLOYER)
    @PostMapping("/api/applications/{id}/rejection")
    public ApplicationDtos.Application rejectApplication(@RequestAttribute(AuthInterceptor.USER) AuthUser user, @PathVariable long id) {
        return applicationService.rejectApplication(user.id(), id);
    }
}
