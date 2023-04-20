package sothoth.tools.db.annotation;

import sothoth.tools.db.model.ColumnDbType;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Created by admin on 2018/12/10.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface Column
{
    /**
     * 列名
     *
     * @return 列名
     */
    String name() default "";

    /**
     * 是否为主键
     *
     * @return 是否主键
     */
    boolean key() default false;

    /**
     * 是否自动增长
     *
     * @return 是否自动增长
     */
    boolean auto() default false;

    /**
     * 非空字段
     *
     * @return 非空字段
     */
    boolean notnull() default false;

    /**
     * 长度（0-未知）
     *
     * @return 长度 (0-未知)
     */
    int length() default 0;

    /**
     * 备注
     *
     * @return 备注
     */
    String remarks() default "";

    /**
     * 缺省值, 用字符串"NULL", 来表示NULL字段
     *
     * @return 缺省值, 用字符串"NULL", 来表示NULL字段
     */
    String value() default "NULL";

    /**
     * 默认支持 几种类型
     *
     * @return 默认支持 几种类型
     * @see ColumnDbType
     */
    String dbType() default "";

    /**
     * 字符集,只在第一次建表时生效
     */
    String character() default "utf8";
}
