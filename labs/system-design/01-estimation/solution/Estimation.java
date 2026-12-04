// Day 15 lab: back-of-envelope estimation drill.
//
// Run:  java Estimation.java        (from this folder; JDK 17+)
//
// Your job: fill in assumptions() for the four scenarios. The calculator turns
// your assumptions into QPS / peak / storage / bandwidth and the self-checks
// verify the results land in the right ORDER OF MAGNITUDE. There is no single
// right answer; pick defensible numbers and be ready to say why.
//
// Rules of thumb: 1 day ~ 10^5 s (86,400). 1M requests/day ~ 12 QPS.

import java.util.*;

public class Estimation {

    /** All numbers are per the units in the comments. */
    record A(
            double writesPerDay,     // new items created per day (messages, URLs, photos, bookings)
            double readsPerWrite,    // read:write ratio (reads / deliveries per created item)
            double peakFactor,       // peak QPS = average QPS x this (typically 2-5)
            double bytesPerItem,     // stored size of one item, in bytes
            double bytesPerRead,     // bytes sent to the client for one read
            double years) {          // retention
    }

    record Result(double writeQps, double readQps, double peakQps,
                  double storagePerYear, double totalStorage, double peakEgressBps) {
    }

    // ---------------------------------------------------------------- calculator (provided)
    static final double DAY = 86_400;

    static Result compute(A a) {
        double w = a.writesPerDay() / DAY;
        double r = w * a.readsPerWrite();
        double peak = (w + r) * a.peakFactor();
        double perYear = a.writesPerDay() * 365 * a.bytesPerItem();
        double egress = r * a.peakFactor() * a.bytesPerRead();
        return new Result(w, r, peak, perYear, perYear * a.years(), egress);
    }

    // ---------------------------------------------------------------- YOUR ASSUMPTIONS
    static A assumptions(String scenario) {
        switch (scenario) {
            case "URL shortener":
                // 100M new URLs / month, 10:1 read:write, keep 5 years, ~500 B per record
                return new A(100e6 / 30, 10, 3, 500, 500, 5);
            case "Chat":
                // 50M DAU x ~40 messages each; ~100 B per message; each message delivered to ~2 recipients
                return new A(50e6 * 40, 2, 3, 100, 100, 1);
            case "Photos":
                // 10M users, ~1 in 5 uploads a photo per day, ~2 MB each, 100 views per upload (thumbnails ~200 KB)
                return new A(10e6 * 0.2, 100, 3, 2e6, 200e3, 5);
            case "TripDesk":
                // 5M bookings/day, ~2 KB per booking row (+ items), ~20 reads per booking, peak x3
                return new A(5e6, 20, 3, 2_000, 5_000, 7);
            default:
                throw new IllegalArgumentException(scenario);
        }
    }

    // ---------------------------------------------------------------- expected orders of magnitude
    // {peakQps lo, hi, storagePerYear lo, hi (bytes), peakEgress lo, hi (bytes/s)}
    static final Map<String, double[]> EXPECTED = new LinkedHashMap<>();
    static {
        EXPECTED.put("URL shortener", new double[]{300, 5e3, 200e9, 2e12, 100e3, 10e6});
        EXPECTED.put("Chat",          new double[]{50e3, 1e6, 20e12, 300e12, 1e6, 100e6});
        EXPECTED.put("Photos",        new double[]{1e3, 50e3, 300e12, 5e15, 100e6, 20e9});
        EXPECTED.put("TripDesk",      new double[]{500, 20e3, 1e12, 20e12, 1e6, 200e6});
    }

    // ---------------------------------------------------------------- pretty printing
    static String qps(double v) { return scale(v, new String[]{"", "k", "M"}, 1000) + "/s"; }
    static String bytes(double v) { return scale(v, new String[]{"B", "KB", "MB", "GB", "TB", "PB"}, 1000); }
    static String scale(double v, String[] units, double base) {
        int i = 0;
        while (v >= base && i < units.length - 1) { v /= base; i++; }
        return String.format("%.1f %s", v, units[i]);
    }

    // ---------------------------------------------------------------- self-check harness
    interface Body { void run() throws Exception; }
    static int failed = 0;
    static void check(String name, Body b) {
        try { b.run(); System.out.println("PASS  " + name); }
        catch (UnsupportedOperationException e) { failed++; System.out.println("FAIL  " + name + "  (TODO: " + e.getMessage() + ")"); }
        catch (Throwable t) { failed++; System.out.println("FAIL  " + name + "  -> " + t); }
    }
    static void require(boolean ok, String msg) { if (!ok) throw new AssertionError(msg); }
    static void inRange(String what, double v, double lo, double hi) {
        require(v >= lo && v <= hi, what + " = " + v + " is outside the expected order of magnitude [" + lo + ", " + hi + "]");
    }

    public static void main(String[] args) {
        check("calculator sanity: 1M req/day ~ 12 QPS", () -> {
            double q = compute(new A(1e6, 0, 1, 1, 1, 1)).writeQps();
            inRange("QPS", q, 11, 12.5);
        });

        System.out.println();
        System.out.printf("%-14s %10s %10s %10s %12s %12s %12s%n",
                "scenario", "write", "read", "peak", "storage/yr", "storage tot", "peak egress");
        for (String s : EXPECTED.keySet()) {
            Result r = compute(assumptions(s));
            System.out.printf("%-14s %10s %10s %10s %12s %12s %12s%n", s, qps(r.writeQps()), qps(r.readQps()),
                    qps(r.peakQps()), bytes(r.storagePerYear()), bytes(r.totalStorage()), bytes(r.peakEgressBps()) + "/s");
        }
        System.out.println();

        for (var e : EXPECTED.entrySet()) {
            double[] x = e.getValue();
            check(e.getKey() + ": peak QPS, storage/yr and egress are plausible", () -> {
                A a = assumptions(e.getKey());
                require(a.writesPerDay() > 0, "fill in assumptions() for this scenario");
                Result r = compute(a);
                inRange("peak QPS", r.peakQps(), x[0], x[1]);
                inRange("storage/yr", r.storagePerYear(), x[2], x[3]);
                inRange("peak egress B/s", r.peakEgressBps(), x[4], x[5]);
            });
        }

        check("TripDesk is a read-mostly OLTP workload (reads > writes)", () -> {
            Result r = compute(assumptions("TripDesk"));
            require(r.readQps() > r.writeQps(), "readQps should exceed writeQps");
        });

        System.out.println(failed == 0 ? "\nALL CHECKS PASSED" : "\n" + failed + " CHECK(S) FAILED");
        System.exit(failed == 0 ? 0 : 1);
    }
}
