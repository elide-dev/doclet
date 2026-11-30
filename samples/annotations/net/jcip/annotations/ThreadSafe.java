package net.jcip.annotations;

import java.lang.annotation.*;

/** Local JCIP annotation fixture for the gallery. */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface ThreadSafe {}
