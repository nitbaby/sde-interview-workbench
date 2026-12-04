import java.util.*;
import java.util.function.Function;
import java.util.stream.*;

/**
 * Day 3 SOLUTION: stream analytics on a Trip dataset.
 * Run:  java TripLab.java      (exit code 0 = all checks pass)
 */
public class TripLab {
    record Trip(String city, String traveller, int nights, double price) {}

    static final List<Trip> TRIPS = List.of(
        new Trip("Paris", "ana", 4, 820), new Trip("Paris", "raj", 2, 410),
        new Trip("Tokyo", "ana", 7, 1900), new Trip("Lisbon", "li", 3, 390),
        new Trip("Tokyo", "li", 5, 1500));

    /** 1. (given) total spend per city, highest first. LinkedHashMap preserves the sort order. */
    static Map<String, Double> spendPerCity(List<Trip> trips) {
        return trips.stream()
            .collect(Collectors.groupingBy(Trip::city, Collectors.summingDouble(Trip::price)))
            .entrySet().stream()
            .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
            .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (a, b) -> a, LinkedHashMap::new));
    }

    /** 2. (given) long (>= 5 nights) vs short trips. */
    static Map<Boolean, List<Trip>> longVsShort(List<Trip> trips) {
        return trips.stream().collect(Collectors.partitioningBy(t -> t.nights() >= 5));
    }

    /** 3. TODO: average price PER NIGHT per traveller = sum(price) / sum(nights) for that traveller. */
    static Map<String, Double> avgPricePerNight(List<Trip> trips) {
        return trips.stream().collect(Collectors.groupingBy(Trip::traveller,
            Collectors.collectingAndThen(
                Collectors.teeing(Collectors.summingDouble(Trip::price),
                                  Collectors.summingInt(Trip::nights),
                                  (price, nights) -> price / nights),
                Function.identity())));
    }

    /** 4. TODO: {min price, max price} in ONE pass using Collectors.teeing. */
    static double[] minMaxPrice(List<Trip> trips) {
        return trips.stream().collect(Collectors.teeing(
            Collectors.minBy(Comparator.comparingDouble(Trip::price)),
            Collectors.maxBy(Comparator.comparingDouble(Trip::price)),
            (min, max) -> new double[] { min.orElseThrow().price(), max.orElseThrow().price() }));
    }

    /** 5. TODO: the traveller with the most DISTINCT cities. Ties: alphabetically first name. */
    static Optional<String> mostWidelyTravelled(List<Trip> trips) {
        return trips.stream()
            .collect(Collectors.groupingBy(Trip::traveller,
                     Collectors.mapping(Trip::city, Collectors.toSet())))
            .entrySet().stream()
            .max(Comparator.<Map.Entry<String, Set<String>>>comparingInt(e -> e.getValue().size())
                           .thenComparing(Map.Entry::getKey, Comparator.reverseOrder()))   // reverse: alphabetically first wins max()
            .map(Map.Entry::getKey);
    }

    /** 6. TODO (flatMap): sorted distinct list of "city:traveller" tags built from a Map<String,List<Trip>>. */
    static List<String> tags(Map<String, List<Trip>> byCity) {
        return byCity.values().stream()
            .flatMap(List::stream)
            .map(t -> t.city() + ":" + t.traveller())
            .distinct().sorted().toList();
    }

    static int failures = 0;
    static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS  " : "FAIL  ") + name);
        if (!ok) failures++;
    }
    static boolean near(double a, double b) { return Math.abs(a - b) < 1e-6; }

    public static void main(String[] args) {
        var spend = spendPerCity(TRIPS);
        check("1. spend per city, highest first: [Tokyo, Paris, Lisbon]",
              List.copyOf(spend.keySet()).equals(List.of("Tokyo", "Paris", "Lisbon")) && near(spend.get("Tokyo"), 3400));

        var parts = longVsShort(TRIPS);
        check("2. partition: 2 long, 3 short", parts.get(true).size() == 2 && parts.get(false).size() == 3);

        var avg = avgPricePerNight(TRIPS);
        check("3. avg/night ana = 2720/11", avg.containsKey("ana") && near(avg.get("ana"), 2720.0 / 11));
        check("3. avg/night raj=205, li=1890/8, 3 travellers",
              avg.size() == 3 && near(avg.getOrDefault("raj", -1.0), 205) && near(avg.getOrDefault("li", -1.0), 1890.0 / 8));

        var mm = minMaxPrice(TRIPS);
        check("4. teeing min/max = 390 / 1900", mm.length == 2 && near(mm[0], 390) && near(mm[1], 1900));

        check("5. widest traveller = ana (Paris, Tokyo) tie-broken alphabetically (ana, li both 2)",
              mostWidelyTravelled(TRIPS).equals(Optional.of("ana")));
        check("5. empty list -> Optional.empty()", mostWidelyTravelled(List.of()).isEmpty());

        var byCity = TRIPS.stream().collect(Collectors.groupingBy(Trip::city));
        check("6. flatMap tags sorted & distinct",
              tags(byCity).equals(List.of("Lisbon:li", "Paris:ana", "Paris:raj", "Tokyo:ana", "Tokyo:li")));

        // Stretch (no check): rewrite #1 as a plain loop. Which version would you rather review?
        System.out.println(failures == 0 ? "\nALL CHECKS PASSED" : "\n" + failures + " CHECK(S) FAILED");
        System.exit(failures == 0 ? 0 : 1);
    }
}
