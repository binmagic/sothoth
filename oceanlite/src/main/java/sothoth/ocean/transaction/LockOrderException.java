package sothoth.ocean.transaction;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.atomic.AtomicLong;

public final class LockOrderException extends RuntimeException
{
    private static final Logger LOGGER = LoggerFactory.getLogger("ocean");
    public static final AtomicLong COUNT = new AtomicLong(0);
    private static final long serialVersionUID = 8671622921249404195L;

    public LockOrderException(RecordKey lockKey)
    {
        long count = COUNT.incrementAndGet();
        LOGGER.warn("[lock exception][lockKey={}][count={}]", lockKey, count);
    }
}
