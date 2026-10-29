package dk.via.shiftmatch.dto;

import java.util.List;

// Dataobjekterne Ansøgere og Ansøger i designdokumentet afsnit 3.5
public record AnsoegereDto(boolean ingenRelevante, List<Ansoeger> ansoegere) {
    public record Ansoeger(long ansoegningId, VikarRef vikar, String status, boolean relevant) {
    }

    public record VikarRef(long id, String navn) {
    }
}
