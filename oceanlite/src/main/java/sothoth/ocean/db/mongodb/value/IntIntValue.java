package sothoth.ocean.db.mongodb.value;

public class IntIntValue extends Value<Integer, Integer>
{
    public IntIntValue()
    {
    }

    public IntIntValue(Integer id, Integer value, long lastUpdateTime)
    {
        super(id, value, lastUpdateTime);
    }
}
