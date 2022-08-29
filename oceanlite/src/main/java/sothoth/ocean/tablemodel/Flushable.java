package sothoth.ocean.tablemodel;

public interface Flushable
{
    int getId();

    void flush() throws Exception;

    void clearFlush();
}
