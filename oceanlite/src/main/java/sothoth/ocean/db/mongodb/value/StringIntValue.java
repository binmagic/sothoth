package sothoth.ocean.db.mongodb.value;

public class StringIntValue extends Value<String, Integer>
{
    public StringIntValue()
    {
    }

    public StringIntValue(String id, Integer value)
    {
        super(id, value);
    }
}
