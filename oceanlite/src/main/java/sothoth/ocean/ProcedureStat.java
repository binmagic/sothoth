package sothoth.ocean;

public class ProcedureStat
{
    private String name;
    public long runningCount;
    public long totalRunNum;
    public long totalRunTime;
    public long lastRunTime;
    public long maxRunTime;

    public ProcedureStat(String name)
    {
        this.name = name;
    }

    public void onRunBegin()
    {
        synchronized (this)
        {
            ++runningCount;
            ++totalRunNum;
        }

    }

    public void onRunEnd(long timeUsed)
    {
        synchronized (this)
        {
            --runningCount;
            totalRunTime += timeUsed;
            if (timeUsed > maxRunTime)
            {
                maxRunTime = timeUsed;
            }
            lastRunTime = timeUsed;
        }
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
