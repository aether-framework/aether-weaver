public static byte[] patch(Weaver weaver, String internalName, byte[] original) {
    byte[] woven = weaver.weave(internalName, original);
    return woven == null ? original : woven;
}
