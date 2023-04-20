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
    private static final Map<Integer, String> JDBC_TYPE_TO_NAME;

    private static final Map<String, Integer> NAME_TO_TYPE;

    private static final Map<Integer, Class> JDBC_TYPE_TO_JAVA;

    static
    {
        JDBC_TYPE_TO_NAME = new HashMap<Integer, String>();
        JDBC_TYPE_TO_NAME.put(Types.ARRAY, "ARRAY"); //$NON-NLS-1$
        JDBC_TYPE_TO_NAME.put(Types.BIGINT, "BIGINT"); //$NON-NLS-1$
        JDBC_TYPE_TO_NAME.put(Types.BINARY, "BINARY"); //$NON-NLS-1$
        JDBC_TYPE_TO_NAME.put(Types.BIT, "BIT"); //$NON-NLS-1$
        JDBC_TYPE_TO_NAME.put(Types.BLOB, "BLOB"); //$NON-NLS-1$
        JDBC_TYPE_TO_NAME.put(Types.BOOLEAN, "BOOLEAN"); //$NON-NLS-1$
        JDBC_TYPE_TO_NAME.put(Types.CHAR, "CHAR"); //$NON-NLS-1$
        JDBC_TYPE_TO_NAME.put(Types.CLOB, "CLOB"); //$NON-NLS-1$
        JDBC_TYPE_TO_NAME.put(Types.DATALINK, "DATALINK"); //$NON-NLS-1$
        JDBC_TYPE_TO_NAME.put(Types.DATE, "DATE"); //$NON-NLS-1$
        JDBC_TYPE_TO_NAME.put(Types.DECIMAL, "DECIMAL"); //$NON-NLS-1$
        JDBC_TYPE_TO_NAME.put(Types.DISTINCT, "DISTINCT"); //$NON-NLS-1$
        JDBC_TYPE_TO_NAME.put(Types.DOUBLE, "DOUBLE"); //$NON-NLS-1$
        JDBC_TYPE_TO_NAME.put(Types.FLOAT, "FLOAT"); //$NON-NLS-1$
        JDBC_TYPE_TO_NAME.put(Types.INTEGER, "INTEGER"); //$NON-NLS-1$
        JDBC_TYPE_TO_NAME.put(Types.JAVA_OBJECT, "JAVA_OBJECT"); //$NON-NLS-1$
        JDBC_TYPE_TO_NAME.put(Types.LONGVARBINARY, "LONGVARBINARY"); //$NON-NLS-1$
        JDBC_TYPE_TO_NAME.put(Types.LONGVARCHAR, "LONGVARCHAR"); //$NON-NLS-1$
        JDBC_TYPE_TO_NAME.put(Types.NCHAR, "NCHAR"); //$NON-NLS-1$
        JDBC_TYPE_TO_NAME.put(Types.NCLOB, "NCLOB"); //$NON-NLS-1$
        JDBC_TYPE_TO_NAME.put(Types.NVARCHAR, "NVARCHAR"); //$NON-NLS-1$
        JDBC_TYPE_TO_NAME.put(Types.LONGNVARCHAR, "LONGNVARCHAR"); //$NON-NLS-1$
        JDBC_TYPE_TO_NAME.put(Types.NULL, "NULL"); //$NON-NLS-1$
        JDBC_TYPE_TO_NAME.put(Types.NUMERIC, "NUMERIC"); //$NON-NLS-1$
        JDBC_TYPE_TO_NAME.put(Types.OTHER, "OTHER"); //$NON-NLS-1$
        JDBC_TYPE_TO_NAME.put(Types.REAL, "REAL"); //$NON-NLS-1$
        JDBC_TYPE_TO_NAME.put(Types.REF, "REF"); //$NON-NLS-1$
        JDBC_TYPE_TO_NAME.put(Types.SMALLINT, "SMALLINT"); //$NON-NLS-1$
        JDBC_TYPE_TO_NAME.put(Types.STRUCT, "STRUCT"); //$NON-NLS-1$
        JDBC_TYPE_TO_NAME.put(Types.TIME, "TIME"); //$NON-NLS-1$
        JDBC_TYPE_TO_NAME.put(Types.TIMESTAMP, "TIMESTAMP"); //$NON-NLS-1$
        JDBC_TYPE_TO_NAME.put(Types.TINYINT, "TINYINT"); //$NON-NLS-1$
        JDBC_TYPE_TO_NAME.put(Types.VARBINARY, "VARBINARY"); //$NON-NLS-1$
        JDBC_TYPE_TO_NAME.put(Types.VARCHAR, "VARCHAR"); //$NON-NLS-1$

        NAME_TO_TYPE = new HashMap<String, Integer>();
        NAME_TO_TYPE.put("ARRAY", Types.ARRAY); //$NON-NLS-1$
        NAME_TO_TYPE.put("BIGINT", Types.BIGINT); //$NON-NLS-1$
        NAME_TO_TYPE.put("BINARY", Types.BINARY); //$NON-NLS-1$
        NAME_TO_TYPE.put("BIT", Types.BIT); //$NON-NLS-1$
        NAME_TO_TYPE.put("BLOB", Types.BLOB); //$NON-NLS-1$
        NAME_TO_TYPE.put("BOOLEAN", Types.BOOLEAN); //$NON-NLS-1$
        NAME_TO_TYPE.put("CHAR", Types.CHAR); //$NON-NLS-1$
        NAME_TO_TYPE.put("CLOB", Types.CLOB); //$NON-NLS-1$
        NAME_TO_TYPE.put("DATALINK", Types.DATALINK); //$NON-NLS-1$
        NAME_TO_TYPE.put("DATE", Types.DATE); //$NON-NLS-1$
        NAME_TO_TYPE.put("DECIMAL", Types.DECIMAL); //$NON-NLS-1$
        NAME_TO_TYPE.put("DISTINCT", Types.DISTINCT); //$NON-NLS-1$
        NAME_TO_TYPE.put("DOUBLE", Types.DOUBLE); //$NON-NLS-1$
        NAME_TO_TYPE.put("FLOAT", Types.FLOAT); //$NON-NLS-1$
        NAME_TO_TYPE.put("INTEGER", Types.INTEGER); //$NON-NLS-1$
        NAME_TO_TYPE.put("JAVA_OBJECT", Types.JAVA_OBJECT); //$NON-NLS-1$
        NAME_TO_TYPE.put("LONGVARBINARY", Types.LONGVARBINARY); //$NON-NLS-1$
        NAME_TO_TYPE.put("LONGVARCHAR", Types.LONGVARCHAR); //$NON-NLS-1$
        NAME_TO_TYPE.put("NCHAR", Types.NCHAR); //$NON-NLS-1$
        NAME_TO_TYPE.put("NCLOB", Types.NCLOB); //$NON-NLS-1$
        NAME_TO_TYPE.put("NVARCHAR", Types.NVARCHAR); //$NON-NLS-1$
        NAME_TO_TYPE.put("LONGNVARCHAR", Types.LONGNVARCHAR); //$NON-NLS-1$
        NAME_TO_TYPE.put("NULL", Types.NULL); //$NON-NLS-1$
        NAME_TO_TYPE.put("NUMERIC", Types.NUMERIC); //$NON-NLS-1$
        NAME_TO_TYPE.put("OTHER", Types.OTHER); //$NON-NLS-1$
        NAME_TO_TYPE.put("REAL", Types.REAL); //$NON-NLS-1$
        NAME_TO_TYPE.put("REF", Types.REF); //$NON-NLS-1$
        NAME_TO_TYPE.put("SMALLINT", Types.SMALLINT); //$NON-NLS-1$
        NAME_TO_TYPE.put("STRUCT", Types.STRUCT); //$NON-NLS-1$
        NAME_TO_TYPE.put("TIME", Types.TIME); //$NON-NLS-1$
        NAME_TO_TYPE.put("TIMESTAMP", Types.TIMESTAMP); //$NON-NLS-1$
        NAME_TO_TYPE.put("TINYINT", Types.TINYINT); //$NON-NLS-1$
        NAME_TO_TYPE.put("VARBINARY", Types.VARBINARY); //$NON-NLS-1$
        NAME_TO_TYPE.put("VARCHAR", Types.VARCHAR); //$NON-NLS-1$

        JDBC_TYPE_TO_JAVA = new HashMap();
        JDBC_TYPE_TO_JAVA.put(Types.ARRAY, Object.class);
        JDBC_TYPE_TO_JAVA.put(Types.BIGINT, Long.class);
        JDBC_TYPE_TO_JAVA.put(Types.BINARY, byte[].class);
        JDBC_TYPE_TO_JAVA.put(Types.BIT, Boolean.class);
        JDBC_TYPE_TO_JAVA.put(Types.BLOB, byte[].class);
        JDBC_TYPE_TO_JAVA.put(Types.BOOLEAN, Boolean.class);
        JDBC_TYPE_TO_JAVA.put(Types.CHAR, String.class);
        JDBC_TYPE_TO_JAVA.put(Types.CLOB, String.class);
        JDBC_TYPE_TO_JAVA.put(Types.DATALINK, Object.class);
        JDBC_TYPE_TO_JAVA.put(Types.DATE, Date.class);
        JDBC_TYPE_TO_JAVA.put(Types.DISTINCT, Object.class);
        JDBC_TYPE_TO_JAVA.put(Types.DOUBLE, Double.class);
        JDBC_TYPE_TO_JAVA.put(Types.FLOAT, Double.class);
        JDBC_TYPE_TO_JAVA.put(Types.INTEGER, Integer.class);
        JDBC_TYPE_TO_JAVA.put(Types.JAVA_OBJECT, Object.class);
        JDBC_TYPE_TO_JAVA.put(Types.LONGNVARCHAR, String.class);
        JDBC_TYPE_TO_JAVA.put(Types.LONGVARBINARY, byte[].class);
        JDBC_TYPE_TO_JAVA.put(Types.LONGVARCHAR, String.class);
        JDBC_TYPE_TO_JAVA.put(Types.NCHAR, String.class);
        JDBC_TYPE_TO_JAVA.put(Types.NCLOB, String.class);
        JDBC_TYPE_TO_JAVA.put(Types.NVARCHAR, String.class);
        JDBC_TYPE_TO_JAVA.put(Types.NULL, Object.class);
        JDBC_TYPE_TO_JAVA.put(Types.OTHER, Object.class);
        JDBC_TYPE_TO_JAVA.put(Types.REAL, Float.class);
        JDBC_TYPE_TO_JAVA.put(Types.REF, Object.class);
        JDBC_TYPE_TO_JAVA.put(Types.SMALLINT, Short.class);
        JDBC_TYPE_TO_JAVA.put(Types.STRUCT, Object.class);
        JDBC_TYPE_TO_JAVA.put(Types.TIME, Date.class);
        JDBC_TYPE_TO_JAVA.put(Types.TIMESTAMP, Date.class);
        JDBC_TYPE_TO_JAVA.put(Types.TINYINT, Integer.class);
        JDBC_TYPE_TO_JAVA.put(Types.VARBINARY, byte[].class);
        JDBC_TYPE_TO_JAVA.put(Types.VARCHAR, String.class);
        JDBC_TYPE_TO_JAVA.put(Types.DECIMAL, BigDecimal.class);
        JDBC_TYPE_TO_JAVA.put(Types.NUMERIC, BigDecimal.class);
    }

    public static int getJdbcTypeByName(String name)
    {
        return NAME_TO_TYPE.get(name);
    }

    public static String getMysqlTypeByJdbcType(int type)
    {
        return JDBC_TYPE_TO_NAME.get(type);
    }

    public static Class getClassByJdbcType(int type)
    {
        return JDBC_TYPE_TO_JAVA.get(type);
    }

}
