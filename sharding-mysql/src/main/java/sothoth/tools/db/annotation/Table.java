package sothoth.tools.db.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Created by admin on 2018/12/10.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface Table
{
    /**
     * 表名
     */
    String name() default "";

    /**
     * 注释
     */
    String remark() default "";

    /**
     * 索引
     */
    Index[] indexes() default {};

    /**
     * 编码
     */
    String character() default "utf8";

    /**
     * 引擎
     */
    String engine() default "InnoDB";
}
