public void ${funName}(${typeName} v)
{
    if (java.util.Objects.equals(${varName}, v))
    {
        return;
    }
    if (sothoth.ocean.tablemodel.TableManager.isLoading())
    {
        ${varName} = v;
        return;
    }
    if (Procedure.isInProcedure())
    {
        Transaction.current().addLog(new Field(this, "${varName}")
        {
            @Override
            public Log createLog()
            {
                return new BasicLog<${boxingName}>(this, ${varName}, v)
                {
                    @Override
                    public void rollback()
                    {
                        ${varName} = old;
                    }
                };
            }
        });
    }

    ${varName} = v;
}
