package dk.via.shiftmatch.controllers;

import dk.via.shiftmatch.dto.EgenVagtDto;
import dk.via.shiftmatch.services.Vagtservice;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/vagter")
public class VagtController {
    private final Vagtservice vagtservice;
    private final long arbejdsgiverId;

    // I walking skeleton er arbejdsgiveren fast. Senere kommer brugeren fra tokenet (DD1).
    public VagtController(Vagtservice vagtservice, @Value("${shiftmatch.skelet.arbejdsgiver-id}") long arbejdsgiverId) {
        this.vagtservice = vagtservice;
        this.arbejdsgiverId = arbejdsgiverId;
    }

    @GetMapping("/egne")
    public List<EgenVagtDto> hentEgneVagter() {
        return vagtservice.hentEgneVagter(arbejdsgiverId);
    }
}
