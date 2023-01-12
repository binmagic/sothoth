package sothoth.tools.db.model;

import java.math.BigDecimal;
import java.sql.Types;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * Created by admin on 2018/12/10.
 */
public class TypeMapping
{
    private static Map<Integer, String> jdbcTypeToName;

    private static Map<String, Integer> nameToType;

    private static Map<Integer, Class> jdbcTypeToJava;

    static
    {
        jdbcTypeToName = new HashMap<Integer, String>();
        jdbcTypeToName.put(Types.ARRAY, "ARRAY"); //$NON-NLS-1$
        jdbcTypeToName.put(Types.BIGINT, "BIGINT"); //$NON-NLS-1$
        jdbcTypeToName.put(Types.BINARY, "BINARY"); //$NON-NLS-1$
        jdbcTypeToName.put(Types.BIT, "BIT"); //$NON-NLS-1$
        jdbcTypeToName.put(Types.BLOB, "BLOB"); //$NON-NLS-1$
        jdbcTypeToName.put(Types.BOOLEAN, "BOOLEAN"); //$NON-NLS-1$
        jdbcTypeToName.put(Types.CHAR, "CHAR"); //$NON-NLS-1$
        jdbcTypeToName.put(Types.CLOB, "CLOB"); //$NON-NLS-1$
        jdbcTypeToName.put(Types.DATALINK, "DATALINK"); //$NON-NLS-1$
        jdbcTypeToName.put(Types.DATE, "DATE"); //$NON-NLS-1$
        jdbcTypeToName.put(Types.DECIMAL, "DECIMAL"); //$NON-NLS-1$
        jdbcTypeToName.put(Types.DISTINCT, "DISTINCT"); //$NON-NLS-1$
        jdbcTypeToName.put(Types.DOUBLE, "DOUBLE"); //$NON-NLS-1$
        jdbcTypeToName.put(Types.FLOAT, "FLOAT"); //$NON-NLS-1$
        jdbcTypeToName.put(Types.INTEGER, "INTEGER"); //$NON-NLS-1$
        jdbcTypeToName.put(Types.JAVA_OBJECT, "JAVA_OBJECT"); //$NON-NLS-1$
        jdbcTypeToName.put(Types.LONGVARBINARY, "LONGVARBINARY"); //$NON-NLS-1$
        jdbcTypeToName.put(Types.LONGVARCHAR, "LONGVARCHAR"); //$NON-NLS-1$
        jdbcTypeToName.put(Types.NCHAR, "NCHAR"); //$NON-NLS-1$
        jdbcTypeToName.put(Types.NCLOB, "NCLOB"); //$NON-NLS-1$
        jdbcTypeToName.put(Types.NVARCHAR, "NVARCHAR"); //$NON-NLS-1$
        jdbcTypeToName.put(Types.LONGNVARCHAR, "LONGNVARCHAR"); //$NON-NLS-1$
        jdbcTypeToName.put(Types.NULL, "NULL"); //$NON-NLS-1$
        jdbcTypeToName.put(Types.NUMERIC, "NUMERIC"); //$NON-NLS-1$
        jdbcTypeToName.put(Types.OTHER, "OTHER"); //$NON-NLS-1$
        jdbcTypeToName.put(Types.REAL, "REAL"); //$NON-NLS-1$
        jdbcTypeToName.put(Types.REF, "REF"); //$NON-NLS-1$
        jdbcTypeToName.put(Types.SMALLINT, "SMALLINT"); //$NON-NLS-1$
        jdbcTypeToName.put(Types.STRUCT, "STRUCT"); //$NON-NLS-1$
        jdbcTypeToName.put(Types.TIME, "TIME"); //$NON-NLS-1$
        jdbcTypeToName.put(Types.TIMESTAMP, "TIMESTAMP"); //$NON-NLS-1$
        jdbcTypeToName.put(Types.TINYINT, "TINYINT"); //$NON-NLS-1$
        jdbcTypeToName.put(Types.VARBINARY, "VARBINARY"); //$NON-NLS-1$
        jdbcTypeToName.put(Types.VARCHAR, "VARCHAR"); //$NON-NLS-1$

        nameToType = new HashMap<String, Integer>();
        nameToType.put("ARRAY", Types.ARRAY); //$NON-NLS-1$
        nameToType.put("BIGINT", Types.BIGINT); //$NON-NLS-1$
        nameToType.put("BINARY", Types.BINARY); //$NON-NLS-1$
        nameToType.put("BIT", Types.BIT); //$NON-NLS-1$
        nameToType.put("BLOB", Types.BLOB); //$NON-NLS-1$
        nameToType.put("BOOLEAN", Types.BOOLEAN); //$NON-NLS-1$
        nameToType.put("CHAR", Types.CHAR); //$NON-NLS-1$
        nameToType.put("CLOB", Types.CLOB); //$NON-NLS-1$
        nameToType.put("DATALINK", Types.DATALINK); //$NON-NLS-1$
        nameToType.put("DATE", Types.DATE); //$NON-NLS-1$
        nameToType.put("DECIMAL", Types.DECIMAL); //$NON-NLS-1$
        nameToType.put("DISTINCT", Types.DISTINCT); //$NON-NLS-1$
        nameToType.put("DOUBLE", Types.DOUBLE); //$NON-NLS-1$
        nameToType.put("FLOAT", Types.FLOAT); //$NON-NLS-1$
        nameToType.put("INTEGER", Types.INTEGER); //$NON-NLS-1$
        nameToType.put("JAVA_OBJECT", Types.JAVA_OBJECT); //$NON-NLS-1$
        nameToType.put("LONGVARBINARY", Types.LONGVARBINARY); //$NON-NLS-1$
        nameToType.put("LONGVARCHAR", Types.LONGVARCHAR); //$NON-NLS-1$
        nameToType.put("NCHAR", Types.NCHAR); //$NON-NLS-1$
        nameToType.put("NCLOB", Types.NCLOB); //$NON-NLS-1$
        nameToType.put("NVARCHAR", Types.NVARCHAR); //$NON-NLS-1$
        nameToType.put("LONGNVARCHAR", Types.LONGNVARCHAR); //$NON-NLS-1$
        nameToType.put("NULL", Types.NULL); //$NON-NLS-1$
        nameToType.put("NUMERIC", Types.NUMERIC); //$NON-NLS-1$
        nameToType.put("OTHER", Types.OTHER); //$NON-NLS-1$
        nameToType.put("REAL", Types.REAL); //$NON-NLS-1$
        nameToType.put("REF", Types.REF); //$NON-NLS-1$
        nameToType.put("SMALLINT", Types.SMALLINT); //$NON-NLS-1$
        nameToType.put("STRUCT", Types.STRUCT); //$NON-NLS-1$
        nameToType.put("TIME", Types.TIME); //$NON-NLS-1$
        nameToType.put("TIMESTAMP", Types.TIMESTAMP); //$NON-NLS-1$
        nameToType.put("TINYINT", Types.TINYINT); //$NON-NLS-1$
        nameToType.put("VARBINARY", Types.VARBINARY); //$NON-NLS-1$
        nameToType.put("VARCHAR", Types.VARCHAR); //$NON-NLS-1$

        jdbcTypeToJava = new HashMap();
        jdbcTypeToJava.put(Types.ARRAY, Object.class);
        jdbcTypeToJava.put(Types.BIGINT, Long.class);
        jdbcTypeToJava.put(Types.BINARY, byte[].class);
        jdbcTypeToJava.put(Types.BIT, Boolean.class);
        jdbcTypeToJava.put(Types.BLOB, byte[].class);
        jdbcTypeToJava.put(Types.BOOLEAN, Boolean.class);
        jdbcTypeToJava.put(Types.CHAR, String.class);
        jdbcTypeToJava.put(Types.CLOB, String.class);
        jdbcTypeToJava.put(Types.DATALINK, Object.class);
        jdbcTypeToJava.put(Types.DATE, Date.class);
        jdbcTypeToJava.put(Types.DISTINCT, Object.class);
        jdbcTypeToJava.put(Types.DOUBLE, Double.class);
        jdbcTypeToJava.put(Types.FLOAT, Double.class);
        jdbcTypeToJava.put(Types.INTEGER, Integer.class);
        jdbcTypeToJava.put(Types.JAVA_OBJECT, Object.class);
        jdbcTypeToJava.put(Types.LONGNVARCHAR, String.class);
        jdbcTypeToJava.put(Types.LONGVARBINARY, byte[].class);
        jdbcTypeToJava.put(Types.LONGVARCHAR, String.class);
        jdbcTypeToJava.put(Types.NCHAR, String.class);
        jdbcTypeToJava.put(Types.NCLOB, String.class);
        jdbcTypeToJava.put(Types.NVARCHAR, String.class);
        jdbcTypeToJava.put(Types.NULL, Object.class);
        jdbcTypeToJava.put(Types.OTHER, Object.class);
        jdbcTypeToJava.put(Types.REAL, Float.class);
        jdbcTypeToJava.put(Types.REF, Object.class);
        jdbcTypeToJava.put(Types.SMALLINT, Short.class);
        jdbcTypeToJava.put(Types.STRUCT, Object.class);
        jdbcTypeToJava.put(Types.TIME, Date.class);
        jdbcTypeToJava.put(Types.TIMESTAMP, Date.class);
        jdbcTypeToJava.put(Types.TINYINT, Integer.class);
        jdbcTypeToJava.put(Types.VARBINARY, byte[].class);
        jdbcTypeToJava.put(Types.VARCHAR, String.class);
        jdbcTypeToJava.put(Types.DECIMAL, BigDecimal.class);
        jdbcTypeToJava.put(Types.NUMERIC, BigDecimal.class);
    }

    public static int getJdbcTypeByName(String name)
    {
        return nameToType.get(name);
    }

    public static String getMysqlTypeByJdbcType(int type)
    {
        return jdbcTypeToName.get(type);
    }


    public static Class getClassByJdbcType(int type)
    {
        return jdbcTypeToJava.get(type);
    }

}
