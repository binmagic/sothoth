package sothoth.ocean.db.mongodb.value;

public class IntStringValue extends Value<Integer, String>
{
    public IntStringValue()
    {
    }

    public IntStringValue(Integer id, String value)
    {
        super(id, value);
    }
}
