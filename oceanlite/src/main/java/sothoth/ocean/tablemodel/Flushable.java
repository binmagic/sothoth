package sothoth.ocean.tablemodel;

public interface Flushable
{
    int getId();

    boolean snapshot();

    void flush() throws Exception;

    void clearFlush();
}
