package sothoth.test.junit;

import org.junit.Assert;
import org.junit.Test;
import sothoth.test.ocean.bean.AccountData;
import sothoth.test.ocean.table.Account2AccountData;

public class MongoTest extends OceanTest
{
    private final String account = "Nicole";
    private final int roleId = 10001;

    @Test
    public void testExists()
    {
        AccountData accountData = Account2AccountData.getNoLock(account);
        Assert.assertNotNull(accountData);
        Assert.assertEquals(roleId, accountData.getRoleId());
    }
}
