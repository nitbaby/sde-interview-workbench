package dev.tripdesk.trip;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/** Slice test: JPA + Flyway only, against the in-memory H2 from application.yml (so the real migrations run). */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class TripRepositoryTest {
    @Autowired TripRepository repo;
    @Autowired PlatformTransactionManager txManager;

    @Test
    void searchesByDestinationCaseInsensitivelyWithPaging() {
        repo.save(new Trip("Reykjavik", LocalDate.of(2030, 3, 1), 4, 2));
        repo.save(new Trip("reykjavik airport", LocalDate.of(2030, 3, 1), 1, 1));
        repo.save(new Trip("Porto", LocalDate.of(2030, 3, 1), 2, 2));
        var page = repo.findByDestinationContainingIgnoreCase("REYKJAVIK", PageRequest.of(0, 1));
        assertThat(page.getTotalElements()).isEqualTo(2);
        assertThat(page.getContent()).hasSize(1);
    }

    /** Two "users" read version 0; the second writer must lose. Separate transactions, like two HTTP requests. */
    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void staleUpdateFailsWithOptimisticLockException() {
        TransactionTemplate tx = new TransactionTemplate(txManager);
        Long id = tx.execute(s -> repo.save(new Trip("Lisbon", LocalDate.of(2030, 3, 1), 4, 2)).getId());
        Trip a = tx.execute(s -> repo.findById(id).orElseThrow());   // detached copies, both at version 0
        Trip b = tx.execute(s -> repo.findById(id).orElseThrow());
        a.setNights(5);
        tx.executeWithoutResult(s -> repo.saveAndFlush(a));          // first writer wins: version 0 -> 1
        b.setNights(9);
        assertThatThrownBy(() -> tx.executeWithoutResult(s -> repo.saveAndFlush(b)))
                .isInstanceOf(ObjectOptimisticLockingFailureException.class);
        tx.executeWithoutResult(s -> repo.deleteById(id));
    }
}
