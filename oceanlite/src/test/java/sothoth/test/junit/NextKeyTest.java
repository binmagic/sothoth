package sothoth.test.junit;

import org.junit.Assert;
import org.junit.Test;
import sothoth.ocean.db.OceanDbEnum;
import sothoth.test.ocean.table.AccountMongodbTable;

public class NextKeyTest extends OceanTest
{
    @Test
    public void getNextKey() throws Exception
    {
        int tableId = AccountMongodbTable.getTable().getId();
        long key = OceanDbEnum.MONGODB.getOceanDb().getNextKey(tableId);
        long nextKey = key + 1;
        OceanDbEnum.MONGODB.getOceanDb().setNextKey(tableId, nextKey);
        key = OceanDbEnum.MONGODB.getOceanDb().getNextKey(tableId);
        Assert.assertEquals(nextKey, key);
    }
}
