package sothoth.ocean.db.mongodb.value;

import lombok.Data;

@Data
public class StringValue implements Value
{
    @SuppressWarnings("checkstyle:MemberName")
    private Object _id;
    private String value;

    public StringValue()
    {
    }

    public StringValue(Object id, String value)
    {
        this._id = id;
        this.value = value;
    }
}
