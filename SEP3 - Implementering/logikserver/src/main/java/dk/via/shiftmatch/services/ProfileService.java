package dk.via.shiftmatch.services;

import dk.via.shiftmatch.dto.DtoMapper;
import dk.via.shiftmatch.dto.ProfileDtos;
import dk.via.shiftmatch.entities.Availability;
import dk.via.shiftmatch.entities.Competence;
import dk.via.shiftmatch.entities.Substitute;
import dk.via.shiftmatch.exceptions.ApiException;
import dk.via.shiftmatch.exceptions.ErrorCode;
import dk.via.shiftmatch.repositories.CompetenceRepository;
import dk.via.shiftmatch.repositories.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

// UC-3 Maintain profile
@Service
public class ProfileService {
    private final UserRepository userRepository;
    private final CompetenceRepository competenceRepository;

    public ProfileService(UserRepository userRepository, CompetenceRepository competenceRepository) {
        this.userRepository = userRepository;
        this.competenceRepository = competenceRepository;
    }

    @Transactional(readOnly = true)
    public ProfileDtos.Profile getProfile(long substituteId) {
        return DtoMapper.profile(substitute(substituteId));
    }

    // FR-04. The same competence is only registered once (UC-3 4a, DD2).
    @Transactional
    public ProfileDtos.Competence addCompetence(long substituteId, String name) {
        Validation.require(name, "Kompetence");
        Substitute substitute = substitute(substituteId);
        Competence competence = findOrCreate(competenceRepository, name);
        if (!substitute.addCompetence(competence)) {
            throw new ApiException(ErrorCode.COMPETENCE_EXISTS, "Kompetencen er allerede registreret på din profil.");
        }
        return DtoMapper.competence(competence);
    }

    // FR-04. The competence no longer counts when applicants are assessed (US-1.3 AK3).
    @Transactional
    public void removeCompetence(long substituteId, long competenceId) {
        substitute(substituteId).removeCompetence(competenceId)
                .orElseThrow(() -> ApiException.notFound("Kompetencen"));
    }

    // FR-05
    @Transactional
    public ProfileDtos.TimeRange addAvailability(long substituteId, OffsetDateTime start, OffsetDateTime end) {
        Substitute substitute = substitute(substituteId);
        Availability added = substitute.addAvailability(Validation.timeRange(start, end));
        userRepository.flush(); // so the new time range gets its id
        return DtoMapper.availability(added);
    }

    // FR-05. The time range no longer counts when applicants are assessed (US-1.4 AK3).
    @Transactional
    public void removeAvailability(long substituteId, long availabilityId) {
        if (!substitute(substituteId).removeAvailability(availabilityId)) {
            throw ApiException.notFound("Tidsrummet");
        }
    }

    private Substitute substitute(long id) {
        return userRepository.findSubstitute(id).orElseThrow(() -> ApiException.notFound("Vikaren"));
    }

    // Competences are stored once with a normalized name and shared by substitutes and shifts (DD2)
    static Competence findOrCreate(CompetenceRepository repository, String name) {
        String normalized = Competence.normalize(name);
        return repository.findByName(normalized).orElseGet(() -> repository.save(new Competence(normalized)));
    }
}
