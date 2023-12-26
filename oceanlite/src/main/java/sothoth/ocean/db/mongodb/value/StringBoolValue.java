package sothoth.ocean.db.mongodb.value;

public class StringBoolValue extends Value<String, Boolean>
{
    public StringBoolValue()
    {
    }

    public StringBoolValue(String id, Boolean value, long lastUpdateTime)
    {
        super(id, value, lastUpdateTime);
    }
}
