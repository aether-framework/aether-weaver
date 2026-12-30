package overloadfixture;

/** Three overloads of one name and two constructors: the everyday shape of a target. */
public class Shop {

    public Shop() {
        Calls.record("Shop()");
    }

    public Shop(final int size) {
        Calls.record("Shop(int) " + size);
    }

    public int price(final int amount) {
        Calls.record("price(int) " + amount);
        return amount;
    }

    public int price(final String code) {
        Calls.record("price(String) " + code);
        return code.length();
    }

    public int price(final int amount, final int count) {
        Calls.record("price(int,int) " + amount + "," + count);
        return amount * count;
    }
}
