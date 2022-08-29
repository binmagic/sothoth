package sothoth.mongodb;

import lombok.Data;
import org.bson.types.ObjectId;

@Data
public class AccountData
{
    private ObjectId id;
    private long roleId;
    private int createTime;
}
