package annotatedfixture;

/** A target that carries class annotations of its own. */
@Deprecated(since = "9")
@Mark("keep")
public class Ledger {

    public String post() {
        return "posted";
    }
}
