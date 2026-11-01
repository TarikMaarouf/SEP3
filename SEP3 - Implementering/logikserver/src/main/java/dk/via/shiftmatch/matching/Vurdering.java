package dk.via.shiftmatch.matching;

import java.util.List;

public record Vurdering(long vagtId, long vikarId, List<KravResultat> krav, boolean tilgaengeligIHeleVagten, boolean relevant) {
    public record KravResultat(String kompetence, boolean opfyldt) {
    }
}
