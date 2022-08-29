package sothoth.ocean;

/**
 * 对某一种Procedure（Procedure的一个子类）的执行情况进行统计
 */
public class ProcedureStat
{
    /**
     * Procedure的Class Name
     */
    private final String name;
    /**
     * 这种Procedure是否正在执行，执行前+1，执行后-1
     */
    public long runningCount;
    public long totalRunNum;
    public long totalRunTime;
    public long lastRunTime;
    public long maxRunTime;

    public ProcedureStat(String name)
    {
        this.name = name;
    }

    public synchronized void onRunBegin()
    {
        ++runningCount;
        ++totalRunNum;
    }

    public synchronized void onRunEnd(long timeUsed)
    {
        --runningCount;
        totalRunTime += timeUsed;
        if (timeUsed > maxRunTime)
        {
            maxRunTime = timeUsed;
        }
        lastRunTime = timeUsed;
    }

    boolean isProcedureRunning()
    {
        return runningCount > 0;
    }

    public long getRunningCount()
    {
        return runningCount;
    }

    public long getTotalRunNum()
    {
        return totalRunNum;
    }

    public long getTotalRunTime()
    {
        return totalRunTime;
    }

    public long getMaxRunTime()
    {
        return maxRunTime;
    }

    @Override
    public String toString()
    {
        return name + ":[runningCount=" + runningCount + ",totalRunNum=" + totalRunNum + ",averageRunTime=" + (totalRunNum == 0 ? 0 : totalRunTime / totalRunNum)
                   + ",maxRunTime=" + maxRunTime + ",lastRunTime=" + lastRunTime + "]";
    }
}
