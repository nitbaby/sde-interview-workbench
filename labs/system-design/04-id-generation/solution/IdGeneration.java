// Day 18 lab: URL shortener ID generation.
//
// Run:  java IdGeneration.java
//
// Three strategies from the design walkthrough:
//   1. Base62 encode/decode          (the alphabet that turns a number into a short code)
//   2. Range allocation              (each app node leases a block of ids; no per-write coordination)
//      + an optional scramble so sequential ids are not guessable
//   3. Hash + collision check        (stateless, but must handle collisions with check-and-retry)
// Implement the TODOs; the self-checks include concurrency and a forced-collision test.

import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

public class IdGeneration {

    static final String ALPHABET = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";
    static final long SPACE_7 = 3_521_614_606_208L;   // 62^7 : number of distinct 7-char codes

    // ================================================================== 1. base62
    /** 0 -> "0", 61 -> "Z", 62 -> "10", 125 -> "21". Negative input -> IllegalArgumentException. */
    static String encode(long n) {
        if (n < 0) throw new IllegalArgumentException("negative: " + n);
        if (n == 0) return "0";
        StringBuilder sb = new StringBuilder();
        while (n > 0) { sb.append(ALPHABET.charAt((int) (n % 62))); n /= 62; }
        return sb.reverse().toString();
    }

    /** Inverse of encode. Empty string or a character outside ALPHABET -> IllegalArgumentException. */
    static long decode(String s) {
        if (s == null || s.isEmpty()) throw new IllegalArgumentException("empty");
        long n = 0;
        for (char c : s.toCharArray()) {
            int d = ALPHABET.indexOf(c);
            if (d < 0) throw new IllegalArgumentException("bad char '" + c + "'");
            n = Math.addExact(Math.multiplyExact(n, 62), d);
        }
        return n;
    }

    /** encode(n) left-padded with '0' to exactly `width` characters. */
    static String encodePadded(long n, int width) {
        String s = encode(n);
        if (s.length() > width) throw new IllegalArgumentException(s + " longer than " + width);
        return "0".repeat(width - s.length()) + s;
    }

    // ================================================================== 2. range allocation
    /** Stands in for the coordinator (a DB row / ZooKeeper / DynamoDB counter): hands out disjoint blocks. */
    static final class Coordinator {
        private final AtomicLong next = new AtomicLong(1);
        final AtomicInteger leases = new AtomicInteger();
        /** returns the first id of a fresh block [start, start + size) */
        long lease(long size) { leases.incrementAndGet(); return next.getAndAdd(size); }
    }

    /** One per app node. Thread-safe. Only talks to the coordinator once per `blockSize` ids. */
    static final class IdAllocator {
        private final Coordinator coordinator; private final long blockSize;
        private long next, end;                    // current block is [next, end)
        IdAllocator(Coordinator c, long blockSize) { this.coordinator = c; this.blockSize = blockSize; }

        synchronized long nextId() {
            if (next >= end) { next = coordinator.lease(blockSize); end = next + blockSize; }
            return next++;
        }
    }

    static final BigInteger MULT = BigInteger.valueOf(2_176_477_521_739L); // ~0.618 * 62^7 and coprime with 62^7 = 2^7 * 31^7, so x -> x*MULT mod 62^7 is a bijection

    /** Make sequential ids look random but stay unique: (id * MULT) mod 62^7. */
    static long scramble(long id) {
        return BigInteger.valueOf(id).multiply(MULT).mod(BigInteger.valueOf(SPACE_7)).longValue();   // product overflows a long, hence BigInteger
    }

    // ================================================================== 3. hash + collision check
    static long sha256Long(String s) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));
            return ByteBuffer.wrap(d).getLong() & Long.MAX_VALUE;
        } catch (Exception e) { throw new IllegalStateException(e); }
    }

    static final class HashShortener {
        private final int codeLen; private final ConcurrentMap<String, String> store;   // code -> url
        final AtomicInteger collisions = new AtomicInteger();
        HashShortener(int codeLen, ConcurrentMap<String, String> store) { this.codeLen = codeLen; this.store = store; }

        String resolve(String code) { return store.get(code); }

        /** Same URL -> same code (idempotent). Different URL that hashes to a taken code -> retry with a salt. */
        String shorten(String url) {
            long space = (long) Math.pow(62, codeLen);
            for (int attempt = 0; attempt < 1000; attempt++) {
                String input = attempt == 0 ? url : url + "#" + attempt;               // salt on retry
                String code = encodePadded(sha256Long(input) % space, codeLen);
                String existing = store.putIfAbsent(code, url);                        // atomic check-and-insert
                if (existing == null || existing.equals(url)) return code;
                collisions.incrementAndGet();
            }
            throw new IllegalStateException("could not find a free code; code space too full");
        }
    }

    // ================================================================== self-checks
    interface Body { void run() throws Exception; }
    static int failed = 0;
    static void check(String name, Body b) {
        try { b.run(); System.out.println("PASS  " + name); }
        catch (UnsupportedOperationException e) { failed++; System.out.println("FAIL  " + name + "  (TODO: " + e.getMessage() + ")"); }
        catch (Throwable t) { failed++; System.out.println("FAIL  " + name + "  -> " + t); }
    }
    static void require(boolean ok, String msg) { if (!ok) throw new AssertionError(msg); }
    static void eq(Object e, Object a, String what) { if (!Objects.equals(e, a)) throw new AssertionError(what + ": expected " + e + " but was " + a); }
    static void expectIae(Runnable r, String what) {
        try { r.run(); } catch (IllegalArgumentException ok) { return; } catch (UnsupportedOperationException u) { throw u; }
        throw new AssertionError(what + ": expected IllegalArgumentException");
    }

    static void runThreads(int n, java.util.function.IntConsumer body) throws Exception {
        ExecutorService ex = Executors.newFixedThreadPool(n);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<?>> fs = new ArrayList<>();
        for (int t = 0; t < n; t++) { final int id = t; fs.add(ex.submit(() -> { go.await(); body.accept(id); return null; })); }
        go.countDown();
        for (Future<?> f : fs) f.get(60, TimeUnit.SECONDS);
        ex.shutdownNow();
    }

    public static void main(String[] args) {
        // ---- base62
        check("base62: known values (0, 61, 62, 125)", () -> {
            eq("0", encode(0), "encode(0)"); eq("Z", encode(61), "encode(61)");
            eq("10", encode(62), "encode(62)"); eq("21", encode(125), "encode(125)");
            eq(125L, decode("21"), "decode(21)");
        });
        check("base62: 62^7 - 1 is 7 chars, 62^7 is 8 chars (7 chars = 3.5 trillion codes)", () -> {
            eq("ZZZZZZZ", encode(SPACE_7 - 1), "max 7-char"); eq(8, encode(SPACE_7).length(), "length of 62^7");
        });
        check("base62: round-trip 200k random longs + edges", () -> {
            Random rnd = new Random(42);
            long[] edges = {0, 1, 61, 62, 63, 3843, 3844, Long.MAX_VALUE, Long.MAX_VALUE - 1};
            for (long e : edges) eq(e, decode(encode(e)), "edge " + e);
            for (int i = 0; i < 200_000; i++) { long n = rnd.nextLong() & Long.MAX_VALUE; eq(n, decode(encode(n)), "n"); }
        });
        check("base62: rejects negative, empty and invalid characters", () -> {
            expectIae(() -> encode(-1), "encode(-1)"); expectIae(() -> decode(""), "decode(\"\")");
            expectIae(() -> decode("ab-c"), "decode(ab-c)"); expectIae(() -> decode("a b"), "decode with space");
        });
        check("base62: codes order-preserving by length (shorter number -> not longer code)", () -> {
            for (long n = 1; n < 100_000; n += 997) require(encode(n).length() >= encode(n / 2).length(), "length not monotone at " + n);
        });

        // ---- range allocator
        check("range allocator: single node, block 1000, 2500 ids -> unique, 3 leases, 3 blocks' worth consumed", () -> {
            Coordinator c = new Coordinator(); IdAllocator a = new IdAllocator(c, 1000);
            Set<Long> seen = new HashSet<>();
            for (int i = 0; i < 2500; i++) require(seen.add(a.nextId()), "duplicate id");
            eq(3, c.leases.get(), "leases");
        });
        check("range allocator: 3 nodes x 8 threads x 20k ids -> all 480k unique, leases ~ ids/block", () -> {
            Coordinator c = new Coordinator();
            IdAllocator[] nodes = {new IdAllocator(c, 1000), new IdAllocator(c, 1000), new IdAllocator(c, 1000)};
            int threads = 24, each = 20_000;
            long[][] out = new long[threads][each];
            runThreads(threads, t -> { for (int i = 0; i < each; i++) out[t][i] = nodes[t % 3].nextId(); });
            long[] all = Arrays.stream(out).flatMapToLong(Arrays::stream).sorted().toArray();
            eq(threads * each, all.length, "count");
            for (int i = 1; i < all.length; i++) if (all[i] == all[i - 1]) throw new AssertionError("duplicate id " + all[i]);
            System.out.println("      " + all.length + " ids from " + c.leases.get() + " coordinator calls (vs " + all.length + " without ranges)");
            require(c.leases.get() <= all.length / 1000 + 3, "too many coordinator round trips: " + c.leases.get());
        });
        check("scramble: bijective on 300k sequential ids, stays within 62^7, hides ordering", () -> {
            Set<Long> seen = new HashSet<>(); int ascending = 0; long prev = -1;
            for (long id = 1; id <= 300_000; id++) {
                long s = scramble(id);
                require(s >= 0 && s < SPACE_7, "out of range " + s);
                require(seen.add(s), "scramble collision at " + id);
                if (s > prev) ascending++;
                prev = s;
            }
            require(ascending < 290_000 && ascending > 10_000, "still looks sequential (" + ascending + " ascending steps)");
            eq(7, encodePadded(scramble(42), 7).length(), "code width");
        });

        // ---- hash + collision check
        check("hash shortener: idempotent, 7-char codes, resolves back", () -> {
            HashShortener h = new HashShortener(7, new ConcurrentHashMap<>());
            String c1 = h.shorten("https://tripdesk.example/trips/42");
            eq(c1, h.shorten("https://tripdesk.example/trips/42"), "same URL twice");
            eq(7, c1.length(), "code length"); eq("https://tripdesk.example/trips/42", h.resolve(c1), "resolve");
        });
        check("hash shortener: collisions are detected and resolved (2-char codes, 2000 urls)", () -> {
            HashShortener h = new HashShortener(2, new ConcurrentHashMap<>());   // only 3,844 codes -> collisions guaranteed
            Map<String, String> codes = new HashMap<>();
            for (int i = 0; i < 2000; i++) { String u = "https://example.com/p/" + i; codes.put(u, h.shorten(u)); }
            eq(2000, new HashSet<>(codes.values()).size(), "distinct codes");
            for (var e : codes.entrySet()) eq(e.getKey(), h.resolve(e.getValue()), "resolve " + e.getValue());
            System.out.println("      " + h.collisions.get() + " collisions resolved by salted retry");
            require(h.collisions.get() > 0, "expected the collision path to be exercised");
        });
        check("hash shortener: 16 threads shortening overlapping URLs -> one code per URL, no overwrites", () -> {
            ConcurrentMap<String, String> store = new ConcurrentHashMap<>();
            HashShortener h = new HashShortener(2, store);
            ConcurrentMap<String, Set<String>> codesSeen = new ConcurrentHashMap<>();
            runThreads(16, t -> { for (int i = 0; i < 2000; i++) {
                String u = "https://example.com/p/" + ((i + t * 7) % 2000);
                codesSeen.computeIfAbsent(u, k -> ConcurrentHashMap.newKeySet()).add(h.shorten(u));
            } });
            eq(2000, codesSeen.size(), "urls");
            for (var e : codesSeen.entrySet()) eq(1, e.getValue().size(), "codes for " + e.getKey());
            eq(2000, store.size(), "stored rows");
            for (var e : codesSeen.entrySet()) eq(e.getKey(), store.get(e.getValue().iterator().next()), "mapping intact");
        });

        System.out.println(failed == 0 ? "\nALL CHECKS PASSED" : "\n" + failed + " CHECK(S) FAILED");
        System.exit(failed == 0 ? 0 : 1);
    }
}
