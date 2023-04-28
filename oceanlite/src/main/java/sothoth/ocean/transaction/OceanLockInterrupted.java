package sothoth.ocean.transaction;

/**
 * 锁请求被 Interrupt 时抛出这个异常。
 */
public class OceanLockInterrupted extends Error
{
    static final long serialVersionUID = -7927226240291624476L;

    public OceanLockInterrupted()
    {
    }

    public OceanLockInterrupted(String message)
    {
        super(message);
    }

    public OceanLockInterrupted(Throwable e)
    {
        super(e);
    }

    public OceanLockInterrupted(String message, Throwable e)
    {
        super(message, e);
    }
}
