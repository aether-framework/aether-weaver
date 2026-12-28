// @start region="weave-in-a-class-loader-of-your-own-plugin"
package com.example.loader.plugin;

public class CheckoutPlugin implements Runnable {

    @Override
    public void run() {
        System.out.println(new Checkout().total());
    }
}
// @end
