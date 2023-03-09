package sothoth.ocean.db.mongodb;

import com.mongodb.client.model.ReplaceOptions;
import org.bson.conversions.Bson;
import sothoth.ocean.base.DbState;

public class ChangedRecord
{
    /**
     * 替换操作的查询filterBson
     */
    public final Bson filterBson;
    /**
     * 新替换的文档pojo对象
     */
    public final Object value;
    public final DbState dbState;

    public ChangedRecord(Bson filterBson, Object value, DbState dbState)
    {
        this.filterBson = filterBson;
        this.value = value;
        this.dbState = dbState;
    }

    public ReplaceOptions replaceOptions()
    {
        return new ReplaceOptions().upsert(dbState == DbState.UNKNOWN);
    }
}
