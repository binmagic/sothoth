package sothoth.test.junit;

import org.junit.runner.RunWith;
import org.junit.runners.Suite;

@RunWith(Suite.class)
@Suite.SuiteClasses({FileDbTest.class, LockTest.class, MongodbTest.class, TransactionTest.class})
public class AllTest
{
}
