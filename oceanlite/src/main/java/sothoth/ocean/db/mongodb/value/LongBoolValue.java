package sothoth.ocean.db.mongodb.value;

public class LongBoolValue extends Value<Long, Boolean>
{
    public LongBoolValue()
    {
    }

    public LongBoolValue(Long id, Boolean value, long lastUpdateTime)
    {
        super(id, value, lastUpdateTime);
    }
}
