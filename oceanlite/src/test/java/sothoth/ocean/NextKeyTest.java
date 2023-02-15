package sothoth.ocean;

import org.junit.Assert;
import org.junit.Test;
import sothoth.test.ocean.table.ComplexMongodbTable;

public class NextKeyTest extends AbstractOceanTest
{
    /**
     * 每次获取表的自动主键都不一样
     */
    @Test
    public void testGetNextKey()
    {
        Long key1 = ComplexMongodbTable.getTable().nextKey();
        Long key2 = ComplexMongodbTable.getTable().nextKey();
        Assert.assertNotEquals(key1, key2);
    }
}
