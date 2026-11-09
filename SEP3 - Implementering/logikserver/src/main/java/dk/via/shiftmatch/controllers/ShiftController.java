package dk.via.shiftmatch.controllers;

import dk.via.shiftmatch.dto.ShiftDtos;
import dk.via.shiftmatch.entities.Role;
import dk.via.shiftmatch.security.AuthInterceptor;
import dk.via.shiftmatch.security.AuthUser;
import dk.via.shiftmatch.security.RequireRole;
import dk.via.shiftmatch.services.ShiftService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// UC-4, UC-5 and UC-6
@RestController
@RequestMapping("/api/shifts")
public class ShiftController {
    private final ShiftService shiftService;

    public ShiftController(ShiftService shiftService) {
        this.shiftService = shiftService;
    }

    @RequireRole(Role.EMPLOYER)
    @PostMapping
    public ResponseEntity<ShiftDtos.Shift> createShift(@RequestAttribute(AuthInterceptor.USER) AuthUser user,
                                                       @RequestBody ShiftDtos.CreateShift body) {
        ShiftDtos.Shift shift = shiftService.createShift(user.id(), body.start(), body.end(), body.description(), body.requiredCompetences());
        return ResponseEntity.status(HttpStatus.CREATED).body(shift);
    }

    @RequireRole(Role.EMPLOYER)
    @GetMapping("/own")
    public List<ShiftDtos.OwnShift> getOwnShifts(@RequestAttribute(AuthInterceptor.USER) AuthUser user) {
        return shiftService.getOwnShifts(user.id());
    }

    @RequireRole(Role.SUBSTITUTE)
    @GetMapping("/open")
    public List<ShiftDtos.Shift> getOpenShifts(@RequestAttribute(AuthInterceptor.USER) AuthUser user,
                                               @RequestParam(defaultValue = "false") boolean suitableOnly) {
        return shiftService.getOpenShifts(user.id(), suitableOnly);
    }

    @RequireRole(Role.SUBSTITUTE)
    @GetMapping("/{id}")
    public ShiftDtos.ShiftDetails getShiftDetails(@RequestAttribute(AuthInterceptor.USER) AuthUser user, @PathVariable long id) {
        return shiftService.getShiftDetails(user.id(), id);
    }
}
