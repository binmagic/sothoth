package sothoth.ocean.db.meta;

public interface Visitor
{
    void visit(Variable key, Variable variable) throws Exception;
}
