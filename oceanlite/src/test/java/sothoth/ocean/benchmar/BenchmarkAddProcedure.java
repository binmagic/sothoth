package sothoth.ocean.benchmar;

import sothoth.ocean.Procedure;
import sothoth.ocean.tablemodel.Table;
import sothoth.test.ocean.bean.ComplexTestBean;
import sothoth.test.ocean.bean.ItemBean;

import java.util.List;

import static sothoth.ocean.OceanBenchmark02.randomException;
import static sothoth.ocean.OceanBenchmark02.randomSleep;
import static sothoth.ocean.OceanBenchmark02.randomTable;

/**
 * @author guozhicheng
 * @time 2023/6/13 19:25
 */
public class BenchmarkAddProcedure extends Procedure
{
    private final int j;
    private final List<Table<Long, ComplexTestBean>> tables;

    public BenchmarkAddProcedure(int j, List<Table<Long, ComplexTestBean>> tables)
    {
        this.j = j;
        this.tables = tables;
    }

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
}
