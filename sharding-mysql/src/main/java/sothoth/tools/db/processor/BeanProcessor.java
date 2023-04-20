package sothoth.tools.db.processor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sothoth.tools.db.model.ModelBuilder;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

public class BeanProcessor
{
    private static final Logger LOGGER = LoggerFactory.getLogger(BeanProcessor.class);

    public BeanProcessor()
    {

    }

    public <T> T toBean(ResultSet rs, Class<T> type) throws SQLException
    {
        try
        {
            List<T> beans = ModelBuilder.build(rs, type);
            return beans.size() > 0 ? beans.get(0) : null;
        }
        catch (Exception e)
        {
            LOGGER.error("error", e);
        }
        return null;
    }

    public <T> List<T> toBeanList(ResultSet rs, Class<T> type) throws SQLException
    {
        try
        {
            return ModelBuilder.build(rs, type);
        }
        catch (Exception e)
        {
            LOGGER.error("error", e);
        }
        return null;
    }

}