package sothoth.tools.db.annotation;

import sothoth.tools.db.DbIndex;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Created by admin on 2018/12/10.
 */
@Target({ElementType.FIELD})
@Retention(RetentionPolicy.RUNTIME)
public @interface Index
{
    /**
     * 索引名
     */
    String name() default "";

    /**
     * 索引类型
     */
    DbIndex.IndexType type() default DbIndex.IndexType.NORMAL;

    /**
     * 索引方法
     */
    DbIndex.IndexMethod methodType() default DbIndex.IndexMethod.BTREE;

    /**
     * 索引字段名
     */
    String[] fields() default {};

    String remark() default "";

}
