package sothoth.ocean.db.mongodb.value;

import lombok.Data;

@Data
public class LongValue implements Value
{
    @SuppressWarnings("checkstyle:MemberName")
    private Object _id;
    private Long value;

    public LongValue()
    {
    }

    public LongValue(Object id, Long value)
    {
        this._id = id;
        this.value = value;
    }
}
