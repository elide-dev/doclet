package org.jspecify.annotations;

import java.lang.annotation.*;

/** Local JSpecify annotation fixture for the gallery. */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.PACKAGE, ElementType.TYPE, ElementType.METHOD, ElementType.CONSTRUCTOR})
public @interface NullUnmarked {}
