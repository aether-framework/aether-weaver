package annotatedfixture;

import de.splatgames.aether.weaver.api.Woven;

/**
 * A target that already carries a {@code @Woven} annotation but no weave record, as a class does
 * whose record a tool stripped.
 */
@Mark("keep")
@Woven(weaver = "0.0.0", fingerprint = "stale")
public class Restamped {

    public String post() {
        return "posted";
    }
}
