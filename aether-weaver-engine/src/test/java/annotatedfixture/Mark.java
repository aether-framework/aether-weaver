package annotatedfixture;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** A runtime-visible class annotation of the kind frameworks look classes up by. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface Mark {

    /**
     * The value the test reads back.
     *
     * @return the value
     */
    String value();
}
