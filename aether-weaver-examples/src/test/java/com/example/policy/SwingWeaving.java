package com.example.policy;

import de.splatgames.aether.weaver.engine.Weaver;
import de.splatgames.aether.weaver.engine.model.WeaveClass;
import de.splatgames.aether.weaver.engine.policy.DefaultWeavePolicy;

import java.util.List;

public final class SwingWeaving {

    private SwingWeaving() {
    }

    // @start region="what-the-policy-refuses-reopen"
    public static DefaultWeavePolicy policy() {
        return DefaultWeavePolicy.builder()
                .allowPackage("javax.swing")
                .build();
    }

    public static Weaver weaver(List<WeaveClass> weaves) {
        return Weaver.builder()
                .weaves(weaves)
                .policy(policy())
                .build();
    }
    // @end
}
