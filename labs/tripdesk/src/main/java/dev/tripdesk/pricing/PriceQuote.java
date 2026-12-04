package dev.tripdesk.pricing;

import java.math.BigDecimal;

/** amount == null && degraded == true means "price unavailable" (fallback was used). */
public record PriceQuote(String tripId, BigDecimal amount, boolean degraded) {}
