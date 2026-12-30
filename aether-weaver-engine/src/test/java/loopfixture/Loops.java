package loopfixture;

/**
 * Methods whose first statement is a loop, so the first instruction of each body is the target of
 * the loop's back edge.
 */
public class Loops {

    public int whileLoop(int n) {
        while (n > 0) {
            n--;
        }
        return n;
    }

    public int doLoop(int n) {
        do {
            n--;
        } while (n > 0);
        return n;
    }

    public int forEver(int n) {
        for (;;) {
            if (n <= 0) {
                return n;
            }
            n--;
        }
    }

    public int whileTrueTry(int n) {
        while (true) {
            try {
                if (n <= 0) {
                    return n;
                }
                n--;
            } catch (final IllegalStateException never) {
                return -1;
            }
        }
    }

    public static int staticWhile(int n) {
        while (n > 0) {
            n--;
        }
        return n;
    }

    public int named(int count) {
        while (count > 0) {
            count--;
        }
        return count;
    }
}
