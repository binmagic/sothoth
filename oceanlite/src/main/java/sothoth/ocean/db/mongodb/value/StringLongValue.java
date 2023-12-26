package sothoth.ocean.db.mongodb.value;

public class StringLongValue extends Value<String, Long>
{
    public StringLongValue()
    {
    }

    public StringLongValue(String id, Long value, long lastUpdateTime)
    {
        super(id, value, lastUpdateTime);
    }
}
