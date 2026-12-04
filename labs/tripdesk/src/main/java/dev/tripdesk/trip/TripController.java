package dev.tripdesk.trip;

import dev.tripdesk.trip.TripDtos.*;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.UriComponentsBuilder;

@RestController
@RequestMapping("/api/trips")
public class TripController {
    private final TripService service;

    public TripController(TripService service) { this.service = service; }

    @PostMapping
    public ResponseEntity<TripResponse> create(@Valid @RequestBody CreateTripRequest req, UriComponentsBuilder uri) {
        TripResponse created = service.create(req);
        return ResponseEntity.created(uri.path("/api/trips/{id}").build(created.id())).body(created);
    }

    @GetMapping("/{id}")
    public TripResponse get(@PathVariable Long id) { return service.get(id); }

    @GetMapping
    public PageResponse<TripResponse> list(@RequestParam(required = false) String destination,
                                           @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return PageResponse.of(service.search(destination, pageable));
    }

    @PutMapping("/{id}")
    public TripResponse update(@PathVariable Long id, @Valid @RequestBody UpdateTripRequest req) {
        return service.update(id, req);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
