package sothoth.test;

import com.hero.x.junit.Execute;
import org.junit.runner.RunWith;
import org.junit.runners.Suite;
import sothoth.test.junit.FileDbTest;
import sothoth.test.junit.LockTest;
import sothoth.test.junit.MongodbTest;
import sothoth.test.junit.TransactionTest;

public class MyExecute
{
    public static void main(String[] args)
    {
        @RunWith(Suite.class)
        @Suite.SuiteClasses({FileDbTest.class, LockTest.class, MongodbTest.class, TransactionTest.class})
        class AllTest
        {
        }
        Execute.run(AllTest.class);
    }
}
