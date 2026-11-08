package dk.via.shiftmatch.services;

import dk.via.shiftmatch.dto.EgenVagtDto;
import dk.via.shiftmatch.entiteter.Kompetence;
import dk.via.shiftmatch.entiteter.Vagt;
import dk.via.shiftmatch.repositories.VagtRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class Vagtservice {
    private final VagtRepository vagtRepository;

    public Vagtservice(VagtRepository vagtRepository) {
        this.vagtRepository = vagtRepository;
    }

    // UC-5, FR-08
    @Transactional(readOnly = true)
    public List<EgenVagtDto> hentEgneVagter(long arbejdsgiverId) {
        return vagtRepository.findByArbejdsgiverIdOrderByTidsrumStart(arbejdsgiverId).stream()
                .map(Vagtservice::tilDto)
                .toList();
    }

    private static EgenVagtDto tilDto(Vagt v) {
        return new EgenVagtDto(v.getId(), v.getTidsrum().getStart(), v.getTidsrum().getSlut(), v.getBeskrivelse(),
                v.getStatus().name(), v.getArbejdsgiver().getNavn(),
                v.getKompetencekrav().stream().map(Kompetence::getNavn).sorted().toList(),
                v.antalAnsoegninger());
    }
}
