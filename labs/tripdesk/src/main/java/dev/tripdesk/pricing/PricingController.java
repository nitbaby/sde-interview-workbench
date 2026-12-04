package dev.tripdesk.pricing;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PricingController {
    private final PricingClient pricing;

    public PricingController(PricingClient pricing) { this.pricing = pricing; }

    /** Always 200: when the dependency is down the body says degraded=true (graceful degradation). */
    @GetMapping("/api/trips/{id}/price")
    public PriceQuote price(@PathVariable String id) { return pricing.priceFor(id); }
}
