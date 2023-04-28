package sothoth.ocean.transaction;

import java.util.concurrent.atomic.AtomicLong;

public final class LockOrderException extends RuntimeException
{
    public static final AtomicLong COUNT = new AtomicLong(0);
    private static final long serialVersionUID = 8671622921249404195L;

    LockOrderException()
    {
        COUNT.incrementAndGet();
        System.out.println("lock exception: " + COUNT.get());
    }
}
