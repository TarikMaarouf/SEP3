package dk.via.shiftmatch.services;

import dk.via.shiftmatch.dto.AnsoegereDto;
import dk.via.shiftmatch.entiteter.Ansoegning;
import dk.via.shiftmatch.entiteter.Vagt;
import dk.via.shiftmatch.entiteter.Vikar;
import dk.via.shiftmatch.fejl.IkkeFundetException;
import dk.via.shiftmatch.matching.MatchingKlient;
import dk.via.shiftmatch.matching.Vurdering;
import dk.via.shiftmatch.repositories.VagtRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class Ansoegningsservice {
    private final VagtRepository vagtRepository;
    private final MatchingKlient matchingKlient;

    public Ansoegningsservice(VagtRepository vagtRepository, MatchingKlient matchingKlient) {
        this.vagtRepository = vagtRepository;
        this.matchingKlient = matchingKlient;
    }

    // UC-9 trin 1–3, FR-15. Forløbet er vist i sekvensdiagrammet i designdokumentet afsnit 5.4.
    @Transactional(readOnly = true)
    public AnsoegereDto hentAnsoegere(long arbejdsgiverId, long vagtId) {
        Vagt vagt = vagtRepository.findById(vagtId)
                .filter(v -> v.getArbejdsgiver().getId() == arbejdsgiverId)
                .orElseThrow(() -> new IkkeFundetException("Vagten findes ikke."));
        List<Ansoegning> ansoegninger = vagt.getAnsoegninger();
        List<Vikar> vikarer = ansoegninger.stream().map(Ansoegning::getVikar).toList();

        Map<Long, Vurdering> vurderinger = matchingKlient.vurderAnsoegere(vagt, vikarer).stream()
                .collect(Collectors.toMap(Vurdering::vikarId, Function.identity()));

        // relevante ansøgere vises først, men de øvrige vises stadig (trin 3, D6)
        List<AnsoegereDto.Ansoeger> ansoegere = ansoegninger.stream()
                .map(a -> new AnsoegereDto.Ansoeger(a.getId(),
                        new AnsoegereDto.VikarRef(a.getVikar().getId(), a.getVikar().getNavn()),
                        a.getStatus().name(),
                        vurderinger.get(a.getVikar().getId()).relevant()))
                .sorted(Comparator.comparing(AnsoegereDto.Ansoeger::relevant).reversed()
                        .thenComparing(a -> a.vikar().navn()))
                .toList();
        boolean ingenRelevante = ansoegere.stream().noneMatch(AnsoegereDto.Ansoeger::relevant);
        return new AnsoegereDto(ingenRelevante, ansoegere);
    }
}
