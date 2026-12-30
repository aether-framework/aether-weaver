package loopfixture;

/** Targets whose HEAD handler throws, so the stack trace shows the line the target frame reports. */
public class Lines {

    public int plain(final int n) {
        return n + 1;
    }

    public int loop(int n) {
        while (n > 0) {
            n--;
        }
        return n;
    }
}
