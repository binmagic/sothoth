package sothoth.tools.db.column;

public enum ColumnType
{
    Auto,
    INT,
    BIGINT,
    BIT,
    SMALLINT,
    TINYINT,
    MEDIUMINT,
    VARCHAR(true),
    TEXT(true),
    TINYTEXT(true),
    MEDIUMTEXT(true),
    LONGTEXT(true),
    DECIMAL,
    LONGBLOB,
    DATETIME,
    DOUBLE,
    FLOAT;

    private final boolean stringType;

    ColumnType(boolean stringType)
    {
        this.stringType = stringType;
    }

    ColumnType()
    {
        this(false);
    }

    public boolean isStringType()
    {
        return stringType;
    }
}
