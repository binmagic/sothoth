public void ${funName}(${typeName} v)
{
    if (java.util.Objects.equals(this.${varName}, v))
    {
        return;
    }
    if (sothoth.ocean.tablemodel.TableManager.isLoading())
    {
        this.${varName} = v;
        return;
    }
    if (Procedure.isInProcedure())
    {
        Transaction.current().addLog(new Field(this, "${varName}")
        {
            @Override
            public Log createLog()
            {
                return new BasicLog<${boxingName}>(this, ${beanName}.this.${varName}, v)
                {
                    @Override
                    public void rollback()
                    {
                        ${beanName}.this.${varName} = old;
                    }
                };
            }
        });
    }

    this.${varName} = v;
}
