package sothoth.ocean.db.mongodb.value;

public class LongIntValue extends Value<Long, Integer>
{
    public LongIntValue()
    {
    }

    public LongIntValue(Long id, Integer value)
    {
        super(id, value);
    }
}
