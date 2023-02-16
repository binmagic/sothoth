package sothoth.ocean;

import org.junit.Assert;
import org.junit.Test;
import sothoth.test.ocean.bean.NumberBox;
import sothoth.test.ocean.table.NumberMongodbTable;

import java.util.concurrent.ThreadLocalRandom;

/**
 * 集合类型存储测试
 */
public class CollectionTransTest extends AbstractOceanTest
{
    @Test
    public void testSet()
    {
        long tableKey = ThreadLocalRandom.current().nextLong();
        new Procedure()
        {
            @Override
            protected boolean process()
            {
                NumberBox numberBox = new NumberBox();
                numberBox.getNumbers().add(1);
                numberBox.getNumbers().add(2);
                return NumberMongodbTable.add(tableKey, numberBox);
            }
        }.call();

        NumberMongodbTable.getTable().invalidateCache(tableKey);

        NumberBox result = NumberMongodbTable.getNoLock(tableKey);
        Assert.assertEquals(2, result.getNumbers().size());
        Assert.assertTrue(result.getNumbers().contains(1));
        Assert.assertTrue(result.getNumbers().contains(2));
    }
}
