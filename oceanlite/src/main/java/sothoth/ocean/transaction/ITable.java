package sothoth.ocean.transaction;

public interface ITable
{
    void commit() throws Exception;

    void rollback();

    void notifyListeners();
}
