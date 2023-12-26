package sothoth.ocean.db.mongodb.value;

public class LongStringValue extends Value<Long, String>
{
    public LongStringValue()
    {
    }

    public LongStringValue(Long id, String value, long lastUpdateTime)
    {
        super(id, value, lastUpdateTime);
    }
}
