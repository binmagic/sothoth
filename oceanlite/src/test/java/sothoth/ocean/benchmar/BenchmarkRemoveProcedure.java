package sothoth.ocean.benchmar;

import sothoth.ocean.Procedure;
import sothoth.ocean.tablemodel.Table;
import sothoth.test.ocean.bean.ComplexTestBean;

import java.util.List;

import static sothoth.ocean.OceanBenchmark02.randomException;
import static sothoth.ocean.OceanBenchmark02.randomSleep;
import static sothoth.ocean.OceanBenchmark02.randomTable;

/**
 * @author guozhicheng
 * @time 2023/6/13 19:35
 */
public class BenchmarkRemoveProcedure extends Procedure
{
    private final int j;
    private final List<Table<Long, ComplexTestBean>> tables;

    public BenchmarkRemoveProcedure(int j, List<Table<Long, ComplexTestBean>> tables)
    {
        this.j = j;
        this.tables = tables;
    }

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
}
