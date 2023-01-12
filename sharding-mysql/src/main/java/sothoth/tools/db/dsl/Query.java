package sothoth.tools.db.dsl;

import sothoth.tools.db.DbProvider;

/**
 * //TODO Created by admin on 2018/12/10.
 */
public class Query
{
    private DbProvider dbProvider;
    private StringBuilder sb = new StringBuilder();

    private Query()
    {
        this.dbProvider = dbProvider;
    }

    public Query select()
    {
        sb.append(" select ");
        return this;
    }

    public Query where()
    {
        sb.append(" where ");
        return this;
    }


    public Query add(String segment)
    {
        sb.append(segment);
        return this;
    }

    public Query in()
    {

        return this;
    }

    public Query order()
    {
        return this;
    }


    public String getSql()
    {
        return sb.toString();
    }
}
