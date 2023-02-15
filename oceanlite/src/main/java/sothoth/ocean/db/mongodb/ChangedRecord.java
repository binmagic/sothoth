package sothoth.ocean.db.mongodb;

import com.mongodb.client.model.ReplaceOptions;
import org.bson.conversions.Bson;
import sothoth.ocean.tablemodel.Record;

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
    public final Record.DbState dbState;

    public ChangedRecord(Bson filterBson, Object value, Record.DbState dbState)
    {
        this.filterBson = filterBson;
        this.value = value;
        this.dbState = dbState;
    }

    public ReplaceOptions replaceOptions()
    {
        return new ReplaceOptions().upsert(dbState == Record.DbState.UNKNOWN);
    }
}
