package dev.tripdesk.pricing;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class StubPriceControllerTest {
    private List<Boolean> failures(StubPriceController c, int n) throws Exception {
        List<Boolean> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            try { c.price("t"); out.add(false); } catch (ResponseStatusException e) { out.add(true); }
        }
        return out;
    }

    @Test
    void sameSeedGivesSameFailureSequence() throws Exception {
        assertThat(failures(new StubPriceController(0.6, 42, 0), 50)).isEqualTo(failures(new StubPriceController(0.6, 42, 0), 50));
    }

    @Test
    void failureRateIsRoughlyHonoured() throws Exception {
        long failed = failures(new StubPriceController(0.6, 7, 0), 2000).stream().filter(b -> b).count();
        assertThat(failed).isBetween(1100L, 1300L);
    }
}
