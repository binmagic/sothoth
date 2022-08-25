package sothoth.ocean.base;

/**
 * Log是一条基本修改记录吗？
 */
public interface Log
{
    void commit();

    void rollback();

    Change getChange();
}
