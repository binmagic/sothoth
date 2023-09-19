package sothoth.ocean.tablemodel;

public interface Flushable
{
    void flush() throws Exception;

    /**
     * 在数据完成落库以后执行，清除落库缓存，重置落库标记
     */
    void clearFlush();

    /**
     * 执行这个方法之前需要锁住系统，不能有任何事务并发执行
     *
     * @return 是否有数据需要落库
     */
    boolean snapshot();

    default void flushHotKeys()
    {

    }

    default void loadHotKeys()
    {

    }

    default void reset()
    {

    }
}
