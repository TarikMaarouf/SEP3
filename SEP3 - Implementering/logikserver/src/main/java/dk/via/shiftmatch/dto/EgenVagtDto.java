package dk.via.shiftmatch.dto;

import java.time.OffsetDateTime;
import java.util.List;

// Dataobjektet EgenVagt i designdokumentet afsnit 3.5
public record EgenVagtDto(long id, OffsetDateTime start, OffsetDateTime slut, String beskrivelse, String status,
                          String arbejdsgiver, List<String> kompetencekrav, int antalAnsoegninger) {
}
