package sothoth.ocean;

public class ProcedureStat
{
    public long runningCount;
    public long totalRunNum;
    public long totalRunTime;
    public long lastRunTime;
    public long maxRunTime;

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
        return "[runningCount=" + runningCount + ",totalRunNum=" + totalRunNum + ",averageRunTime=" + (totalRunNum == 0 ? 0 : totalRunTime / totalRunNum)
                       + ",maxRunTime=" + maxRunTime + ",lastRunTime=" + lastRunTime + "]";
    }
}
