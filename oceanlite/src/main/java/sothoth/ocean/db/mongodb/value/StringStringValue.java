package sothoth.ocean.db.mongodb.value;

public class StringStringValue extends Value<String, String>
{
    public StringStringValue()
    {
    }

    public StringStringValue(String id, String value, long lastUpdateTime)
    {
        super(id, value, lastUpdateTime);
    }
}
