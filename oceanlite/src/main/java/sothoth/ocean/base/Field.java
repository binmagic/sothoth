package sothoth.ocean.base;

/**
 * Field表示Bean里的一个变量吗？parent是那个Bean，fieldName是变量的名字
 */
public class Field
{
    private final Bean parent;
    private final String fieldName;
    /**
     * 附加值，用于区别不同的Field，当parent和fieldName相同的时候，至少有一个不同的属性
     */
    private final Object extra;

    public Field(Bean parent, String fieldName)
    {
        this.parent = parent;
        this.fieldName = fieldName;
        this.extra = null;
    }

    public Field(Bean parent, String fieldName, Object extra)
    {
        this.parent = parent;
        this.fieldName = fieldName;
        this.extra = extra;
    }

    public final Bean getParent()
    {
        return parent;
    }

    public final String getFieldName()
    {
        return fieldName;
    }

    public final Object getExtra()
    {
        return extra;
    }

    public final void notifyLog(Log log)
    {
        parent.notifyLog(new LogNotify(this, log));
    }

    public Log createLog()
    {
        return null;
    }

    @Override
    public final int hashCode()
    {
        if (extra == null)
        {
            return parent.hash ^ fieldName.hashCode();
        }
        else
        {
            return parent.hash ^ fieldName.hashCode() ^ extra.hashCode();
        }
    }

    @Override
    public final boolean equals(Object obj)
    {
        if (obj instanceof Field)
        {
            Field other = (Field)obj;
            if (extra == null)
            {
                return other.parent == parent && other.fieldName.equals(fieldName) && other.extra == null;
            }
            else if (other.extra != null)
            {
                return other.parent == parent && other.fieldName.equals(fieldName) && other.extra.equals(extra);
            }
        }

        return false;
    }
}
