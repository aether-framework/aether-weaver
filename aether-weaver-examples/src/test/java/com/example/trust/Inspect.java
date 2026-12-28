// @start region="who-can-change-inspect"
package com.example.trust;

import de.splatgames.aether.weaver.api.Woven;

public class Inspect {

    public static void main(String[] args) {
        Woven woven = Checkout.class.getAnnotation(Woven.class);
        System.out.println("weaver:      " + woven.weaver());
        System.out.println("fingerprint: " + woven.fingerprint());
        System.out.println("detail:      " + woven.detail());
        System.out.println("flags:       " + woven.flags());
        System.out.println("weaves:      " + String.join(", ", woven.weaves()));
        System.out.println("entries:     " + woven.entries().length);
    }
}
// @end
