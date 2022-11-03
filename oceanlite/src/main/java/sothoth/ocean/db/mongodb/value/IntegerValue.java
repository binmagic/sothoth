package sothoth.ocean.db.mongodb.value;

import lombok.Data;

@Data
public class IntegerValue implements Value
{
    @SuppressWarnings("checkstyle:MemberName")
    private Object _id;
    private Integer value;

    public IntegerValue()
    {
    }

    public IntegerValue(Object id, Integer value)
    {
        this._id = id;
        this.value = value;
    }
}
