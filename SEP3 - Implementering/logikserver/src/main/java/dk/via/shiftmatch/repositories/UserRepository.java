package dk.via.shiftmatch.repositories;

import dk.via.shiftmatch.entities.Employer;
import dk.via.shiftmatch.entities.Substitute;
import dk.via.shiftmatch.entities.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    @Query("select s from Substitute s where s.id = :id")
    Optional<Substitute> findSubstitute(@Param("id") Long id);

    @Query("select e from Employer e where e.id = :id")
    Optional<Employer> findEmployer(@Param("id") Long id);

    // SELECT ... FOR UPDATE, so the substitute cannot be approved for two overlapping shifts at the same time
    // (NFR-05, design document section 5.5)
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Substitute s where s.id = :id")
    Optional<Substitute> lockSubstitute(@Param("id") Long id);
}
