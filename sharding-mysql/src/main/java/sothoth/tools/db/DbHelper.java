package sothoth.tools.db;

import com.google.common.collect.Lists;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sothoth.tools.db.handlers.BeanHandler;
import sothoth.tools.db.handlers.BeanListHandler;
import sothoth.tools.db.handlers.ResultSetHandler;
import sothoth.tools.db.model.ModelMeta;
import sothoth.tools.db.model.ModelMetaMapper;
import sothoth.tools.db.tools.ObjectUtils;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Created by admin on 2018/12/11.
 */
public class DbHelper
{

    public static final Logger log = LoggerFactory.getLogger(DbHelper.class);

    public static final Object[] NULL_PARA_ARRAY = new Object[0];

    private DbConnectProvider dbConnectProvider;


    public DbHelper(DbConnectProvider dbConnectProvider)
    {
        this.dbConnectProvider = dbConnectProvider;
        dbConnectProvider.init();
    }

    //	private Pair<DbProvider, String> modelPre(Class clazz, Map<String, Object> obj) throws SQLException
    //	{
    //
    //		ModelMeta meta = ModelMetaMapper.getModelMeta(clazz);
    //
    ////		SharedRuleProvider sharedRuleProvider = meta.getSharedRuleProvider() == null ? this.sharedProvider : meta.getSharedRuleProvider();
    //
    ////		Pair<String, String> pair = sharedRuleProvider.getSharedInfo(dbConnectProvider, meta, obj);
    //
    ////		String providerName = pair.getOne();
    ////		String tblName = pair.getTwo();
    //
    //		DataSource dataSource = dbConnectProvider.getDataSource();
    //
    ////		DbProvider provider = dbConnectProvider.getProviderByName(providerName);
    //
    ////		if(provider == null)
    ////		{
    ////			throw new IllegalArgumentException(String.format("没有名字叫做[%s]的数据源", providerName));
    ////		}
    //
    ////		for(DbProvider dbProvider : dbConnectProvider.getAllProvider())
    ////		{
    ////			//表格准备与更新
    ////			ModelMetaMapper.checkTableMeta(dbProvider, meta, tblName);
    ////		}
    ////
    ////		return new Pair<>(provider, tblName);
    //		return null;
    //	}

    /**
     * 保存对象
     *
     * @param model
     */
    public boolean save(Object model) throws IllegalAccessException, SQLException
    {
        ModelMeta meta = ModelMetaMapper.getModelMeta(model.getClass());

        Map<String, Object> attrs = ObjectUtils.toMap(model);

        String tblName = meta.getTableName();
        StringBuilder sql = new StringBuilder();

        List<Object> paras = new ArrayList();

        DbProvider dbProvider = dbConnectProvider.getFristProvider();
        dbProvider.dialect.forModelSave(tblName, meta, attrs, sql, paras);

        Connection conn = null;
        PreparedStatement pst = null;
        int result = 0;
        try
        {
            conn = dbConnectProvider.getDataSource().getConnection();
            pst = conn.prepareStatement(sql.toString(), Statement.RETURN_GENERATED_KEYS);
            dbProvider.dialect.fillStatement(pst, paras);
            result = pst.executeUpdate();
            dbProvider.dialect.getModelGeneratedKey(model, pst, meta);
            return result >= 1;
        }
        catch (Exception e)
        {
            throw new RuntimeException(e);
        }
        finally
        {
            dbProvider.close(pst, conn);
        }
    }

    /**
     * 更新对象
     *
     * @param model
     */
    public boolean update(Object model) throws IllegalAccessException, SQLException
    {
        Map<String, Object> attrs = ObjectUtils.toMap(model);

        ModelMeta meta = ModelMetaMapper.getModelMeta(model.getClass());

        DbProvider provider = dbConnectProvider.getFristProvider();
        String tblName = meta.getTableName();

        StringBuilder sql = new StringBuilder();

        List<Object> paras = new ArrayList();

        provider.dialect.forModelUpdate(tblName, meta, attrs, sql, paras);

        Connection conn = null;
        PreparedStatement pst = null;
        int result = 0;
        try
        {
            conn = dbConnectProvider.getDataSource().getConnection();
            pst = conn.prepareStatement(sql.toString(), Statement.RETURN_GENERATED_KEYS);
            provider.dialect.fillStatement(pst, paras);
            result = pst.executeUpdate();
            return result >= 1;
        }
        catch (Exception e)
        {
            throw new RuntimeException(e);
        }
        finally
        {
            provider.close(pst, conn);
        }
    }

    @SuppressWarnings("unchecked")
    public <T> T findById(Class clazz, Object... idValues) throws SQLException
    {
        ModelMeta meta = ModelMetaMapper.getModelMeta(clazz);

        if (meta.getPrimaryKey().length != idValues.length)
        {
            throw new IllegalArgumentException("id values error, need " + meta.getPrimaryKey().length + " id value");
        }
        Map<String, Object> params = new HashMap();

        for (int i = 0; i < meta.getPrimaryKey().length; i++)
        {
            params.put(meta.getPrimaryKey()[i], idValues[i]);
        }

        DbProvider provider = dbConnectProvider.getFristProvider();
        String tblName = meta.getTableName();

        String sql = provider.dialect.forModelFindById(tblName, meta, "*");

        T result = (T)find(sql, new BeanHandler<>(clazz), idValues);

        return result;
    }

    public void deleteByColumns(Class clazz, Map<String, Object> params) throws SQLException
    {

        ModelMeta meta = ModelMetaMapper.getModelMeta(clazz);

        String[] columns = params.keySet().toArray(new String[0]);

        DbProvider provider = dbConnectProvider.getFristProvider();
        String tblName = meta.getTableName();

        String sql = provider.dialect.forModelDelByColumns(tblName, meta, columns);

        Object[] _params = new Object[columns.length];

        for (int i = 0; i < columns.length; i++)
        {
            _params[i] = params.get(columns[i]);
        }

        Connection conn = null;
        PreparedStatement pst = null;
        try
        {
            conn = dbConnectProvider.getDataSource().getConnection();
            pst = conn.prepareStatement(sql);
            provider.dialect.fillStatement(pst, Arrays.stream(_params).collect(Collectors.toList()));
            pst.executeUpdate();
        }
        catch (Exception e)
        {
            throw new RuntimeException(e);
        }
        finally
        {
            provider.close(pst, conn);
        }
    }

    public void deleteById(Class clazz, Object... idValues) throws SQLException
    {

        ModelMeta meta = ModelMetaMapper.getModelMeta(clazz);

        if (meta.getPrimaryKey().length != idValues.length)
        {
            throw new IllegalArgumentException("id values error, need " + meta.getPrimaryKey().length + " id value");
        }
        Map<String, Object> params = new HashMap();

        List<Object> list = new ArrayList<>(meta.getPrimaryKey().length);

        for (int i = 0; i < meta.getPrimaryKey().length; i++)
        {
            params.put(meta.getPrimaryKey()[i], idValues[i]);
            list.add(idValues[i]);
        }

        DbProvider provider = dbConnectProvider.getFristProvider();
        String tblName = meta.getTableName();

        String sql = provider.dialect.forModelDelById(tblName, meta);

        Connection conn = null;
        PreparedStatement pst = null;
        try
        {
            conn = dbConnectProvider.getDataSource().getConnection();
            pst = conn.prepareStatement(sql);
            provider.dialect.fillStatement(pst, list);
            pst.executeUpdate();
        }
        finally
        {
            provider.close(pst, conn);
        }

    }

    @SuppressWarnings("unchecked")
    public <T> List<T> findByColumn(Class clazz, Map<String, Object> params) throws SQLException
    {

        ModelMeta meta = ModelMetaMapper.getModelMeta(clazz);

        String[] columns = params.keySet().toArray(new String[0]);

        DbProvider provider = dbConnectProvider.getFristProvider();
        String tblName = meta.getTableName();

        String sql = provider.dialect.forModelFindByColumns(tblName, meta, columns, "*");

        Object[] ps = new Object[columns.length];

        for (int i = 0; i < columns.length; i++)
        {
            ps[i] = params.get(columns[i]);
        }

        return find(sql, new BeanListHandler<T>(clazz), ps);
    }

    @SuppressWarnings("unchecked")
    public <T> T find(String sql, ResultSetHandler<T> handler) throws SQLException
    {
        return find(sql, handler, NULL_PARA_ARRAY);
    }

    @SuppressWarnings("unchecked")
    public <T> T find(String sql, ResultSetHandler<T> handler, Object... paras) throws SQLException
    {

        DbProvider dbProvider = dbConnectProvider.getFristProvider();

        Connection conn = dbConnectProvider.getDataSource().getConnection();

        PreparedStatement pst = null;
        try
        {
            pst = conn.prepareStatement(sql);
            dbProvider.dialect.fillStatement(pst, Lists.newArrayList(paras));
            ResultSet rs = pst.executeQuery();

            return handler.handle(rs);
        }
        finally
        {
            dbProvider.close(pst, conn);
        }
    }

    public int execute(String sql, Object... paras) throws SQLException
    {

        DbProvider dbProvider = dbConnectProvider.getFristProvider();

        Connection conn = dbConnectProvider.getDataSource().getConnection();

        PreparedStatement pst = null;
        try
        {
            pst = conn.prepareStatement(sql);
            dbProvider.dialect.fillStatement(pst, Lists.newArrayList(paras));
            return pst.executeUpdate();
        }
        finally
        {
            dbProvider.close(pst, conn);
        }
    }


    public DbConnectProvider getDbConnectProvider()
    {
        return dbConnectProvider;
    }
}
