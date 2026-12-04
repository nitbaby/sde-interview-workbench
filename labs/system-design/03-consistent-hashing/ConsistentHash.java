// Day 16 lab: consistent hashing ring with virtual nodes.
//
// Run:  java ConsistentHash.java
//
// Implement addNode / removeNode / getNode on the Ring. The checks measure
//   * only ~1/N of keys move when a node joins or leaves (vs ~all with hash % N)
//   * keys spread evenly when each physical node owns many virtual nodes
// and print the statistics so you can see the effect of the vnode count.

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

public class ConsistentHash {

    /** 64-bit hash: first 8 bytes of MD5 (good spread, stable across JVMs; String.hashCode is NOT good enough). */
    static long hash(String s) {
        try {
            byte[] d = MessageDigest.getInstance("MD5").digest(s.getBytes(StandardCharsets.UTF_8));
            return ByteBuffer.wrap(d).getLong();
        } catch (Exception e) { throw new IllegalStateException(e); }
    }

    static final class Ring {
        private final int vnodes;
        private final TreeMap<Long, String> ring = new TreeMap<>();   // position on the ring -> physical node
        private final Set<String> nodes = new LinkedHashSet<>();

        Ring(int vnodes) { this.vnodes = vnodes; }

        Set<String> nodes() { return Collections.unmodifiableSet(nodes); }

        /** Put `vnodes` points on the ring for this node, at hash(node + "#" + i). */
        synchronized void addNode(String node) {
            // TODO: for i in [0, vnodes): ring.put(hash(node + "#" + i), node); remember the node in `nodes`
            throw new UnsupportedOperationException("Ring.addNode");
        }

        /** Remove every virtual point of this node. */
        synchronized void removeNode(String node) {
            // TODO: remove the same points you added
            throw new UnsupportedOperationException("Ring.removeNode");
        }

        /** The owner of `key`: first ring point clockwise (>=) from hash(key), wrapping to the lowest point. null if empty. */
        synchronized String getNode(String key) {
            // TODO: ring.ceilingEntry(hash(key)); if null wrap around with ring.firstEntry(); empty ring -> null
            throw new UnsupportedOperationException("Ring.getNode");
        }
    }

    // ------------------------------------------------------------------ helpers
    static Ring ringOf(int vnodes, int n) {
        Ring r = new Ring(vnodes);
        for (int i = 0; i < n; i++) r.addNode("node-" + i);
        return r;
    }
    static List<String> keys(int n) {
        List<String> ks = new ArrayList<>(n);
        for (int i = 0; i < n; i++) ks.add("trip:" + i);
        return ks;
    }
    static Map<String, String> assign(Ring r, List<String> keys) {
        Map<String, String> m = new HashMap<>();
        for (String k : keys) m.put(k, r.getNode(k));
        return m;
    }
    /** coefficient of variation (stddev / mean) of per-node key counts */
    static double cv(Map<String, Integer> counts) {
        double mean = counts.values().stream().mapToInt(i -> i).average().orElse(0);
        double var = counts.values().stream().mapToDouble(i -> (i - mean) * (i - mean)).average().orElse(0);
        return Math.sqrt(var) / mean;
    }
    static Map<String, Integer> distribution(Ring r, List<String> keys) {
        Map<String, Integer> c = new TreeMap<>();
        for (String n : r.nodes()) c.put(n, 0);
        for (String k : keys) c.merge(r.getNode(k), 1, Integer::sum);
        return c;
    }
    static void printDistribution(String label, Map<String, Integer> c, int total) {
        int min = Collections.min(c.values()), max = Collections.max(c.values());
        double mean = total / (double) c.size();
        System.out.printf("      %s: min=%d max=%d mean=%.0f max/mean=%.2f cv=%.3f%n", label, min, max, mean, max / mean, cv(c));
    }

    // ------------------------------------------------------------------ self-checks
    interface Body { void run() throws Exception; }
    static int failed = 0;
    static void check(String name, Body b) {
        try { b.run(); System.out.println("PASS  " + name); }
        catch (UnsupportedOperationException e) { failed++; System.out.println("FAIL  " + name + "  (TODO: " + e.getMessage() + ")"); }
        catch (Throwable t) { failed++; System.out.println("FAIL  " + name + "  -> " + t); }
    }
    static void require(boolean ok, String msg) { if (!ok) throw new AssertionError(msg); }

    public static void main(String[] args) {
        final List<String> KEYS = keys(100_000);

        check("empty ring returns null", () -> require(new Ring(100).getNode("x") == null, "expected null"));

        check("deterministic and always maps to a member node", () -> {
            Ring r = ringOf(100, 5);
            for (String k : KEYS.subList(0, 2000)) {
                String a = r.getNode(k);
                require(a != null && r.nodes().contains(a), "bad owner for " + k);
                require(a.equals(r.getNode(k)), "not deterministic for " + k);
            }
            require(ringOf(100, 5).getNode("trip:7").equals(r.getNode("trip:7")), "differs between identical rings");
        });

        check("adding a 6th node moves ~1/6 of keys, and only onto the new node", () -> {
            Ring r = ringOf(200, 5);
            Map<String, String> before = assign(r, KEYS);
            r.addNode("node-5");
            Map<String, String> after = assign(r, KEYS);
            int moved = 0, movedElsewhere = 0;
            for (String k : KEYS) if (!before.get(k).equals(after.get(k))) { moved++; if (!after.get(k).equals("node-5")) movedElsewhere++; }
            double frac = moved / (double) KEYS.size();
            // naive modulo hashing for comparison
            int naiveMoved = 0;
            for (String k : KEYS) if (Math.floorMod(hash(k), 5) != Math.floorMod(hash(k), 6)) naiveMoved++;
            System.out.printf("      ring moved %.1f%% of keys (ideal 16.7%%); hash %% N would move %.1f%%%n", 100 * frac, 100.0 * naiveMoved / KEYS.size());
            require(frac > 0.10 && frac < 0.25, "moved fraction " + frac + " not near 1/6");
            require(movedElsewhere == 0, movedElsewhere + " keys moved between OLD nodes (should only move to the new node)");
        });

        check("removing a node moves only that node's keys (~1/5), spread over the rest", () -> {
            Ring r = ringOf(200, 5);
            Map<String, String> before = assign(r, KEYS);
            r.removeNode("node-2");
            Map<String, String> after = assign(r, KEYS);
            int moved = 0, owned = 0;
            for (String k : KEYS) {
                if (before.get(k).equals("node-2")) owned++;
                if (!before.get(k).equals(after.get(k))) { moved++; require(before.get(k).equals("node-2"), "key not owned by node-2 moved: " + k); }
                require(!"node-2".equals(after.get(k)), "removed node still owns " + k);
            }
            double frac = moved / (double) KEYS.size();
            System.out.printf("      moved %.1f%% of keys (ideal 20.0%%)%n", 100 * frac);
            require(moved == owned, "moved " + moved + " but node-2 owned " + owned);
            require(frac > 0.13 && frac < 0.28, "moved fraction " + frac + " not near 1/5");
            Map<String, Integer> d = distribution(r, KEYS);
            require(d.size() == 4 && Collections.min(d.values()) > 0.15 * KEYS.size(), "load not absorbed by the remaining nodes: " + d);
        });

        check("with 200 vnodes/node keys spread evenly (max/mean < 1.30, cv < 0.12) and better than 1 vnode", () -> {
            Map<String, Integer> many = distribution(ringOf(200, 5), KEYS);
            Map<String, Integer> one = distribution(ringOf(1, 5), KEYS);
            System.out.println("      per-node counts, 200 vnodes: " + many);
            printDistribution("200 vnodes", many, KEYS.size());
            printDistribution("  1 vnode ", one, KEYS.size());
            double max = Collections.max(many.values()) / (KEYS.size() / 5.0);
            require(max < 1.30, "max/mean " + max);
            require(cv(many) < 0.12, "cv " + cv(many));
            require(cv(many) < cv(one), "more vnodes should be more even than 1 vnode");
        });

        check("idempotent add/remove (adding twice or removing unknown node is harmless)", () -> {
            Ring r = ringOf(50, 3);
            Map<String, String> before = assign(r, KEYS.subList(0, 5000));
            r.addNode("node-1"); r.removeNode("ghost");
            require(before.equals(assign(r, KEYS.subList(0, 5000))), "mapping changed");
        });

        System.out.println(failed == 0 ? "\nALL CHECKS PASSED" : "\n" + failed + " CHECK(S) FAILED");
        System.exit(failed == 0 ? 0 : 1);
    }
}
