package sothoth.tools.db.index;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

@Retention(RetentionPolicy.RUNTIME)
public @interface Index
{
    String name() default "";

    String[] fields();

    IndexType type() default IndexType.NORMAL;

    IndexMethod method() default IndexMethod.BTREE;
}
