package sothoth.ocean.db.mongodb.value;

public class IntLongValue extends Value<Integer, Long>
{
    public IntLongValue()
    {
    }

    public IntLongValue(Integer id, Long value)
    {
        super(id, value);
    }
}
