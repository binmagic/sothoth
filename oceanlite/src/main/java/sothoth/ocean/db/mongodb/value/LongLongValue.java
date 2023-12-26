package sothoth.ocean.db.mongodb.value;

public class LongLongValue extends Value<Long, Long>
{
    public LongLongValue()
    {
    }

    public LongLongValue(Long id, Long value, long lastUpdateTime)
    {
        super(id, value, lastUpdateTime);
    }
}
