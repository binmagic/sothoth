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
     * @return 索引名
     */
    String name() default "";

    /**
     * @return 索引类型
     */
    DbIndex.IndexType type() default DbIndex.IndexType.NORMAL;

    /**
     * @return 索引方法
     */
    DbIndex.IndexMethod methodType() default DbIndex.IndexMethod.BTREE;

    /**
     * @return 索引字段名
     */
    String[] fields() default {};

    String remark() default "";

}
