package dk.via.shiftmatch.entiteter;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("ARBEJDSGIVER")
public class Arbejdsgiver extends Bruger {
    @Override
    public Rolle getRolle() {
        return Rolle.ARBEJDSGIVER;
    }
}
