package com.example.extend;

import de.splatgames.aether.weaver.engine.Weaver;

import java.util.List;

public final class WovenCheckout extends ClassLoader {

    private final byte[] woven;

    private WovenCheckout(byte[] woven) {
        super(WovenCheckout.class.getClassLoader());
        this.woven = woven;
    }

    @Override
    protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
        if (!name.equals(Checkout.class.getName())) {
            return super.loadClass(name, resolve);
        }
        synchronized (getClassLoadingLock(name)) {
            Class<?> loaded = findLoadedClass(name);
            return loaded != null ? loaded : defineClass(name, woven, 0, woven.length);
        }
    }

    public static void totalWith(Weaver weaver) throws Exception {
        byte[] woven = weaver.weave(ShopWeaving.internalName(Checkout.class),
                ShopWeaving.classFile(Checkout.class), WovenCheckout.class.getClassLoader());
        if (woven == null) {
            System.out.println("Checkout was not woven");
            return;
        }
        Class<?> type = new WovenCheckout(woven).loadClass(Checkout.class.getName());
        Object checkout = type.getDeclaredConstructor().newInstance();
        Object sum = type.getMethod("total", Cart.class).invoke(checkout, new Cart(List.of(250, 1000)));
        System.out.println(sum);
    }
}
