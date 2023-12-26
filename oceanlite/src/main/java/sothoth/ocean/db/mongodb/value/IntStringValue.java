package sothoth.ocean.db.mongodb.value;

public class IntStringValue extends Value<Integer, String>
{
    public IntStringValue()
    {
    }

    public IntStringValue(Integer id, String value, long lastUpdateTime)
    {
        super(id, value, lastUpdateTime);
    }
}
