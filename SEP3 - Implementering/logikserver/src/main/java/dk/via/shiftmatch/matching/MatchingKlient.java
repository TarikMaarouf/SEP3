package dk.via.shiftmatch.matching;

import dk.via.shiftmatch.entiteter.Vagt;
import dk.via.shiftmatch.entiteter.Vikar;

import java.util.List;

// Grænseflade til matchingserveren, så servicerne kan testes uden en kørende matchingserver (NFR-09)
public interface MatchingKlient {
    List<Vurdering> vurderAnsoegere(Vagt vagt, List<Vikar> vikarer);
}
