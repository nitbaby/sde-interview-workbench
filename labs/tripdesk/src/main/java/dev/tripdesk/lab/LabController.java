package dev.tripdesk.lab;

import dev.tripdesk.lab.LabService.LabResult;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/lab")
public class LabController {
    private final LabService lab;

    public LabController(LabService lab) { this.lab = lab; }

    @PostMapping("/seed")
    public Map<String, Integer> seed(@RequestParam(defaultValue = "20") int trips,
                                     @RequestParam(defaultValue = "3") int bookingsPerTrip) {
        return Map.of("trips", lab.seed(trips, bookingsPerTrip), "bookingsPerTrip", bookingsPerTrip);
    }

    @GetMapping("/n-plus-one/slow")
    public LabResult slow() { return lab.slow(); }

    @GetMapping("/n-plus-one/fast-join-fetch")
    public LabResult fastJoinFetch() { return lab.fastJoinFetch(); }

    @GetMapping("/n-plus-one/fast-entity-graph")
    public LabResult fastEntityGraph() { return lab.fastEntityGraph(); }
}
