package de.splatgames.aether.weaver.engine.inject;

import de.splatgames.aether.weaver.engine.WovenFixture;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import overloadfixture.Basket;
import overloadfixture.BasketRedirectWeave;
import overloadfixture.BasketWrapWeave;
import overloadfixture.Calls;
import overloadfixture.IntConstructorWeave;
import overloadfixture.IntPriceWeave;
import overloadfixture.Measure;
import overloadfixture.MeasureWeave;
import overloadfixture.Shop;
import overloadfixture.StringPriceWeave;

import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A declaration that selects one overload, one constructor or one method with a compiler bridge
 * changes that method and no other method of the same name.
 *
 * @author Erik Pförtner
 * @since 0.1.4
 */
class OverloadTargetingTest {

    @BeforeEach
    void forgetEarlierCalls() {
        Calls.RECORD.clear();
    }

    @Test
    @DisplayName("a HEAD injection into price(String) runs in price(String) only")
    void injectionReachesOnlyTheSelectedOverload() throws Exception {
        final WovenFixture woven = WovenFixture.weave(Shop.class, StringPriceWeave.class);
        final Object shop = woven.define().getConstructor().newInstance();

        call(shop, "price", new Class<?>[]{int.class}, 3);
        call(shop, "price", new Class<?>[]{String.class}, "ab");
        call(shop, "price", new Class<?>[]{int.class, int.class}, 2, 5);

        assertThat(Calls.RECORD).containsExactly(
                "Shop()",
                "price(int) 3",
                "handler for price(String)",
                "price(String) ab",
                "price(int,int) 2,5");
    }

    @Test
    @DisplayName("a handler capturing the argument of price(int) is woven and leaves price(String) alone")
    void capturingHandlerIsWovenIntoTheSelectedOverloadOnly() throws Exception {
        final WovenFixture woven = WovenFixture.weave(Shop.class, IntPriceWeave.class);
        final Object shop = woven.define().getConstructor().newInstance();

        call(shop, "price", new Class<?>[]{int.class}, 7);
        call(shop, "price", new Class<?>[]{String.class}, "xyz");

        assertThat(woven.reported()).isEmpty();
        assertThat(Calls.RECORD).containsExactly(
                "Shop()",
                "handler for price(int) 7",
                "price(int) 7",
                "price(String) xyz");
    }

    @Test
    @DisplayName("an injection into the constructor Shop(int) runs in that constructor only")
    void injectionReachesOnlyTheSelectedConstructor() throws Exception {
        final WovenFixture woven = WovenFixture.weave(Shop.class, IntConstructorWeave.class);
        final Class<?> type = woven.define();

        type.getConstructor().newInstance();
        type.getConstructor(int.class).newInstance(4);

        assertThat(woven.reported()).isEmpty();
        assertThat(Calls.RECORD).containsExactly(
                "Shop()",
                "handler for Shop(int) 4",
                "Shop(int) 4");
    }

    @Test
    @DisplayName("an injection into apply(String) leaves its compiler bridge intact, and the JVM accepts the class")
    void bridgeOfTheSelectedMethodStaysIntact() throws Exception {
        final WovenFixture woven = WovenFixture.weave(Measure.class, MeasureWeave.class);

        @SuppressWarnings("unchecked")
        final Function<String, Integer> measure =
                (Function<String, Integer>) woven.define().getConstructor().newInstance();
        final Integer length = measure.apply("abcd");

        assertThat(length).isEqualTo(4);
        assertThat(Calls.RECORD).containsExactly("handler for apply(String) abcd");
    }

    @Test
    @DisplayName("a redirect in total(String) replaces the call there and not in total(String,String)")
    void redirectReachesOnlyTheSelectedOverload() throws Exception {
        final WovenFixture woven = WovenFixture.weave(Basket.class, BasketRedirectWeave.class);
        final Object basket = woven.define().getConstructor().newInstance();

        final Object single = call(basket, "total", new Class<?>[]{String.class}, "ab");
        final Object pair = call(basket, "total", new Class<?>[]{String.class, String.class}, "ab", "cde");

        assertThat(woven.reported()).isEmpty();
        assertThat(single).isEqualTo(101);
        assertThat(pair).isEqualTo(5);
    }

    @Test
    @DisplayName("a wrap in total(String) wraps the call there and not in total(String,String)")
    void wrapReachesOnlyTheSelectedOverload() throws Exception {
        final WovenFixture woven = WovenFixture.weave(Basket.class, BasketWrapWeave.class);
        final Object basket = woven.define().getConstructor().newInstance();

        final Object single = call(basket, "total", new Class<?>[]{String.class}, "ab");
        final Object pair = call(basket, "total", new Class<?>[]{String.class, String.class}, "ab", "cde");

        assertThat(woven.reported()).isEmpty();
        assertThat(single).isEqualTo(21);
        assertThat(pair).isEqualTo(5);
    }

    private static Object call(@NotNull final Object receiver, @NotNull final String name,
                               final Class<?> @NotNull [] parameters, final Object @NotNull ... arguments)
            throws Exception {
        return receiver.getClass().getMethod(name, parameters).invoke(receiver, arguments);
    }
}
