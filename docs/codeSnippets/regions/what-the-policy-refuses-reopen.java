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
