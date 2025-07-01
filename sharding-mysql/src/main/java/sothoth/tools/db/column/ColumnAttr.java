package sothoth.tools.db.column;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface ColumnAttr
{
    String comment() default "";

    ColumnType type() default ColumnType.Auto;

    boolean nullable() default true;

    boolean autoIncrement() default false;

    int length() default 0;

    String defaultValue() default "";

    String characterSet() default "";//仅在字符串类型生效

    String collate() default "";

    int numericPrecision() default 0;

    int numericScale() default 0;
}
