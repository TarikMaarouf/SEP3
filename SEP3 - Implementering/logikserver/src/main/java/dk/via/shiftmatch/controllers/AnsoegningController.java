package dk.via.shiftmatch.controllers;

import dk.via.shiftmatch.dto.AnsoegereDto;
import dk.via.shiftmatch.services.Ansoegningsservice;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AnsoegningController {
    private final Ansoegningsservice ansoegningsservice;
    private final long arbejdsgiverId;

    // I walking skeleton er arbejdsgiveren fast. Senere kommer brugeren fra tokenet (DD1).
    public AnsoegningController(Ansoegningsservice ansoegningsservice,
                                @Value("${shiftmatch.skelet.arbejdsgiver-id}") long arbejdsgiverId) {
        this.ansoegningsservice = ansoegningsservice;
        this.arbejdsgiverId = arbejdsgiverId;
    }

    @GetMapping("/api/vagter/{id}/ansoegninger")
    public AnsoegereDto hentAnsoegere(@PathVariable long id) {
        return ansoegningsservice.hentAnsoegere(arbejdsgiverId, id);
    }
}
