import java.util.*;

/**
 * Day 3 SOLUTION: sealed interface + records + pattern-matching switch (Java 21).
 * Run:  java Payments.java      (exit code 0 = all checks pass)
 */
public class Payments {
    sealed interface Payment permits Card, Wallet, Voucher, Crypto {}
    record Card(String last4) implements Payment {}
    record Wallet(String provider) implements Payment {}
    record Voucher(String code, int pctOff) implements Payment {}
    record Crypto(String chain) implements Payment {}

    /** Given: exhaustive switch, no default branch. Try deleting a case: the compiler complains. */
    static String describe(Payment p) {
        return switch (p) {
            case Card c -> "card ending " + c.last4();
            case Wallet w -> "wallet via " + w.provider();
            case Voucher v when v.pctOff() >= 50 -> "big voucher " + v.code();
            case Voucher v -> "voucher " + v.code();
            case Crypto c -> "crypto on " + c.chain();
        };
    }

    /**
     * TODO 1: fee in cents for a payment of `amountCents`:
     *   Card -> 2% (rounded down), Wallet -> flat 30, Voucher -> 0.
     * Use an exhaustive pattern switch with NO default.
     */
    static long fee(Payment p, long amountCents) {
        return switch (p) {
            case Card c -> amountCents * 2 / 100;
            case Wallet w -> 30;
            case Voucher v -> 0;
            case Crypto c -> 100;
        };
    }

    /**
     * TODO 2: add a 4th variant `record Crypto(String chain) implements Payment` to the permits list,
     * then make fee()/describe() handle it (fee = 100, describe = "crypto on <chain>").
     * Observe: describe() fails to COMPILE until you handle it. That is the point of sealed types.
     * (Leave the check below commented until you are done.)
     */

    /** TODO 3: record deconstruction. Return the 4 digits of a Card, or the voucher code, else "n/a". */
    static String identifier(Object o) {
        return switch (o) {
            case Card(var last4) -> last4;
            case Voucher(var code, var pct) -> code;
            default -> "n/a";
        };
    }

    static int failures = 0;
    static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS  " : "FAIL  ") + name);
        if (!ok) failures++;
    }

    public static void main(String[] args) {
        check("describe card", describe(new Card("4242")).equals("card ending 4242"));
        check("describe wallet", describe(new Wallet("apple")).equals("wallet via apple"));
        check("describe small voucher", describe(new Voucher("X1", 10)).equals("voucher X1"));
        check("describe big voucher (guard)", describe(new Voucher("X2", 50)).equals("big voucher X2"));

        check("fee card 2% of 10_099 = 201", fee(new Card("1"), 10_099) == 201);
        check("fee wallet flat 30", fee(new Wallet("w"), 10_099) == 30);
        check("fee voucher 0", fee(new Voucher("v", 5), 10_099) == 0);

        check("identifier card", identifier(new Card("4242")).equals("4242"));
        check("identifier voucher", identifier(new Voucher("ABC", 5)).equals("ABC"));
        check("identifier other", identifier("hello").equals("n/a"));

        check("crypto", describe(new Crypto("eth")).equals("crypto on eth") && fee(new Crypto("eth"), 5) == 100);

        System.out.println(failures == 0 ? "\nALL CHECKS PASSED" : "\n" + failures + " CHECK(S) FAILED");
        System.exit(failures == 0 ? 0 : 1);
    }
}
