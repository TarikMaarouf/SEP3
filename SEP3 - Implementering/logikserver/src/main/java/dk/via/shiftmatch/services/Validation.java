package dk.via.shiftmatch.services;

import dk.via.shiftmatch.entities.TimeRange;
import dk.via.shiftmatch.exceptions.ApiException;
import dk.via.shiftmatch.exceptions.ErrorCode;

import java.time.OffsetDateTime;

// Shared checks of the input from the web server
final class Validation {
    private Validation() {
    }

    static void require(String value, String field) {
        if (value == null || value.isBlank()) {
            throw ApiException.missingField(field);
        }
    }

    static void require(Object value, String field) {
        if (value == null) {
            throw ApiException.missingField(field);
        }
    }

    // The end time must be after the start time (UC-3 6a, UC-4 5a)
    static TimeRange timeRange(OffsetDateTime start, OffsetDateTime end) {
        require(start, "Starttidspunkt");
        require(end, "Sluttidspunkt");
        if (!end.isAfter(start)) {
            throw new ApiException(ErrorCode.INVALID_TIME_RANGE, "Sluttidspunktet skal ligge efter starttidspunktet.");
        }
        return new TimeRange(start, end);
    }
}
