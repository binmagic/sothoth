package sothoth.ocean.base;

import java.util.ArrayList;
import java.util.List;

public final class LogNotify
{
    private List<Field> path = new ArrayList<>();
    private Log log;

    public LogNotify(Field logKey, Log log)
    {
        this.path.add(logKey);
        this.log = log;
    }

    public boolean isLast()
    {
        return this.path.isEmpty();
    }

    public Field last()
    {
        if (path.isEmpty())
        {
            return null;
        }

        return path.get(path.size() - 1);
    }

    public LogNotify push(Field logKey)
    {
        this.path.add(logKey);
        return this;
    }

    public Field pop()
    {
        return this.path.remove(this.path.size() - 1);
    }

    public Log getLog()
    {
        return log;
    }

    public Change getChange()
    {
        return this.log.getChange();
    }

    public int size()
    {
        return path.size();
    }

    public List<Field> getPath()
    {
        return path;
    }
}
