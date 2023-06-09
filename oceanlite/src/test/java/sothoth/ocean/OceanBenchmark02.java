package sothoth.ocean;

import org.junit.Test;
import sothoth.ocean.tablemodel.Table;
import sothoth.test.ocean.bean.ComplexTestBean;
import sothoth.test.ocean.bean.ItemBean;
import sothoth.test.ocean.table.ComplexMongodbTable;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * @author guozhicheng
 * @time 2023/6/8 11:45
 */
public class OceanBenchmark02 extends AbstractOceanTest
{
    int sec = 300;
    int query = 3000;
    int update = 1000;
    int remove = 500;
    int insert = 500;
    int tableSize = 100_0000;
    private final int opCount = 5000;
    private final int maxTableSize = 20;
    private final String randomProbability = "0.9999";
    private final int randomSleepBound = 3000;
    private final long opInterval = 1000;

    @Test
    public void test()
    {
        for (int i = 0; i < tableSize; i++)
        {
            final int j = i;
            new Procedure()
            {
                @Override
                protected boolean process() throws Exception
                {
                    ComplexTestBean bean = new ComplexTestBean();
                    ItemBean itemBean2 = new ItemBean();
                    itemBean2.setConfigId(2);
                    ItemBean itemBean3 = new ItemBean();
                    itemBean3.setConfigId(3);
                    ItemBean itemBean4 = new ItemBean();
                    itemBean4.setConfigId(4);

                    bean.setIntNumber(j);
                    bean.setFloatNumber(j);
                    bean.setLongNumber(j);
                    bean.setStrValue(String.valueOf(j));

                    bean.getIntList().add(j);
                    bean.getStringList().add(String.valueOf(j));
                    bean.getIntMap().put(j, (long)j);
                    bean.getLongMap().put((long)j, String.valueOf(j));
                    bean.getStrMap().put(String.valueOf(j), j);
                    bean.getLongSet().add((long)j);
                    bean.getStrSet().add(String.valueOf(j));

                    bean.getMainBean().setConfigId(1);
                    bean.getMainBean().getProperties().add(String.valueOf(j));
                    bean.getBeanList().add(itemBean2);
                    bean.getBeanSet().add(itemBean3);
                    bean.getBeanMap().put(4, itemBean4);
                    ComplexMongodbTable.add((long)j, bean);
                    return true;
                }
            }.call();
        }
    }

    @Test
    public void test2() throws InterruptedException, ClassNotFoundException, InvocationTargetException, NoSuchMethodException, IllegalAccessException
    {
        List<Table<Long, ComplexTestBean>> tableList = new ArrayList<>();
        for (int i = 0; i < maxTableSize; i++)
        {
            Table<Long, ComplexTestBean> table = initTables(i + 1);
            tableList.add(table);
        }
        final List<Table<Long, ComplexTestBean>> tables = Collections.unmodifiableList(tableList);

        final Random random = new Random();
        long endTime = System.currentTimeMillis() + sec * 1000L;
        while (System.currentTimeMillis() < endTime)
        {
            int ran = random.nextInt(5000);
            for (int i = 0; i < opCount; i++)
            {
                final int j = i;
                if (ran < 1000)
                {
                    new Procedure()
                    {
                        @Override
                        protected boolean process() throws Exception
                        {
                            final Table<Long, ComplexTestBean> table = randomTable(tables);
                            ComplexTestBean bean = table.get((long)j);
                            if (null != bean)
                            {
                                return true;
                            }

                            bean = new ComplexTestBean();
                            ItemBean itemBean2 = new ItemBean();
                            itemBean2.setConfigId(2);
                            ItemBean itemBean3 = new ItemBean();
                            itemBean3.setConfigId(3);
                            ItemBean itemBean4 = new ItemBean();
                            itemBean4.setConfigId(4);

                            bean.setIntNumber(j);
                            bean.setFloatNumber(j);
                            bean.setLongNumber(j);
                            bean.setStrValue(String.valueOf(j));

                            bean.getIntList().add(j);
                            bean.getStringList().add(String.valueOf(j));
                            bean.getIntMap().put(j, (long)j);
                            bean.getLongMap().put((long)j, String.valueOf(j));
                            bean.getStrMap().put(String.valueOf(j), j);
                            bean.getLongSet().add((long)j);
                            bean.getStrSet().add(String.valueOf(j));

                            bean.getMainBean().setConfigId(1);
                            bean.getMainBean().getProperties().add(String.valueOf(j));
                            bean.getBeanList().add(itemBean2);
                            bean.getBeanSet().add(itemBean3);
                            bean.getBeanMap().put(4, itemBean4);

                            table.add((long)j, bean);
                            randomException();
                            randomSleep();
                            return true;
                        }
                    }.submit();
                }
                else if (ran < 2000)
                {
                    new Procedure()
                    {
                        @Override
                        protected boolean process() throws Exception
                        {
                            Table<Long, ComplexTestBean> table = randomTable(tables);
                            ComplexTestBean bean = table.get((long)j);
                            if (null == bean)
                            {
                                return true;
                            }

                            table.del((long)j);
                            randomException();
                            randomSleep();
                            return true;
                        }
                    }.submit();
                }
                else if (ran < 3000)
                {
                    new Procedure()
                    {
                        @Override
                        protected boolean process() throws Exception
                        {
                            Table<Long, ComplexTestBean> table = randomTable(tables);
                            ComplexTestBean bean = table.get((long)j);
                            if (null == bean)
                            {
                                bean = new ComplexTestBean();
                            }

                            ItemBean itemBean2 = new ItemBean();
                            itemBean2.setConfigId(2 + j);
                            ItemBean itemBean3 = new ItemBean();
                            itemBean3.setConfigId(3 + j);
                            ItemBean itemBean4 = new ItemBean();
                            itemBean4.setConfigId(4 + j);

                            bean.setIntNumber(j);
                            bean.setFloatNumber(j);
                            bean.setLongNumber(j);
                            bean.setStrValue(String.valueOf(j));

                            bean.getIntList().add(j);
                            bean.getStringList().add(String.valueOf(j));
                            bean.getIntMap().put(j, (long)j);
                            bean.getLongMap().put((long)j, String.valueOf(j));
                            bean.getStrMap().put(String.valueOf(j), j);
                            bean.getLongSet().add((long)j);
                            bean.getStrSet().add(String.valueOf(j));

                            bean.getMainBean().setConfigId(1);
                            bean.getMainBean().getProperties().add(String.valueOf(j));
                            bean.getBeanList().add(itemBean2);
                            bean.getBeanSet().add(itemBean3);
                            bean.getBeanMap().put(4, itemBean4);
                            table.replace((long)j, bean);
                            randomException();
                            randomSleep();
                            return true;
                        }
                    }.submit();
                }
                else if (ran < 4000)
                {
                    new Procedure()
                    {
                        @Override
                        protected boolean process() throws Exception
                        {
                            ComplexTestBean bean = randomTable(tables).get((long)j);
                            randomException();
                            randomSleep();
                            return true;
                        }
                    }.submit();

                    new Procedure()
                    {
                        @Override
                        protected boolean process() throws Exception
                        {
                            ComplexTestBean bean = randomTable(tables).getNoLock((long)j);
                            randomException();
                            randomSleep();
                            return true;
                        }
                    }.submit();
                }
            }

            Thread.sleep(opInterval);
        }
    }

    private Table<Long, ComplexTestBean> initTables(int num)
            throws ClassNotFoundException, NoSuchMethodException, InvocationTargetException, IllegalAccessException
    {
        String className = "sothoth.test.ocean.table.ComplexMongodbTable" + num;
        Class<?> targetClass = Class.forName(className);
        String methodName = "getTable";
        Class<?>[] parameterTypes = new Class<?>[0];
        Method method = targetClass.getDeclaredMethod(methodName, parameterTypes);
        method.setAccessible(true);
        Object result = method.invoke(null);
        return (Table<Long, ComplexTestBean>)result;
    }
    
    private Table<Long, ComplexTestBean> randomTable(List<Table<Long, ComplexTestBean>> tables)
    {
        Random random = new Random();
        int index = random.nextInt(maxTableSize);
        return tables.get(index);
    }

    private void randomSleep() throws InterruptedException
    {
        if (notTriggerBug())
        {
            return;
        }

        Random random = new Random();
        int sleep = random.nextInt(randomSleepBound);
        sleep = Math.max(1, sleep);
        Thread.sleep(sleep);
    }

    private void randomException()
    {
        if (notTriggerBug())
        {
            return;
        }

        throw new RuntimeException("app error");
    }

    private boolean notTriggerBug()
    {
        Random random = new Random();
        BigDecimal ranNum = BigDecimal.valueOf(random.nextDouble());
        BigDecimal openNum = new BigDecimal(randomProbability);
        return ranNum.compareTo(openNum) <= 0;
    }
}
