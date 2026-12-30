package overloadfixture;

/** Two overloads that call the same method at the same position of their bodies. */
public class Basket {

    public int total(final String item) {
        return lookup(item) + 1;
    }

    public int total(final String item, final String other) {
        return lookup(item) + lookup(other);
    }

    public int lookup(final String item) {
        return item.length();
    }
}
