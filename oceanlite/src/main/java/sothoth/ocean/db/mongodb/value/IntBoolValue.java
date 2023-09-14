package sothoth.ocean.db.mongodb.value;

public class IntBoolValue extends Value<Integer, Boolean>
{
    public IntBoolValue()
    {
    }

    public IntBoolValue(Integer id, Boolean value)
    {
        super(id, value);
    }
}
