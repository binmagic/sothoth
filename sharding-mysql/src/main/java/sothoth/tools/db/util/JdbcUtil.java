package sothoth.tools.db.util;

import lombok.extern.slf4j.Slf4j;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Slf4j
public class JdbcUtil
{
    public static <T> Optional<T> queryObject(DataSource dataSource, String sql, ExceptionalFunction<ResultSet, T> handler)
    {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery())
        {
            String url = connection.getMetaData().getURL();
            log.info("queryObject,url:{},sql:\n{}", url, sql);
            if (rs.next())
            {
                return Optional.of(wrapHandler(handler, rs));
            }
            return Optional.empty();
        } catch (Exception e)
        {
            throw new RuntimeException("执行查询失败: " + sql, e);
        }
    }

    public static void queryListWithCallback(DataSource dataSource, String sql, ExceptionalConsumer<ResultSet> consumer)
    {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery())
        {
            String url = connection.getMetaData().getURL();
            log.info("queryListWithCallback,url:{},sql:\n{}", url, sql);
            while (rs.next())
            {
                wrapConsumer(consumer, rs);
            }
        } catch (Exception e)
        {
            throw new RuntimeException("执行查询失败: " + sql, e);
        }
    }

    public static <T> List<T> queryList(DataSource dataSource, String sql, ExceptionalFunction<ResultSet, T> handler)
    {
        List<T> result = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery())
        {

            String url = connection.getMetaData().getURL();
            log.info("queryList,url:{},sql:\n{}", url, sql);
            while (rs.next())
            {
                T one = wrapHandler(handler, rs);
                result.add(one);
            }
            return result;
        } catch (Exception e)
        {
            throw new RuntimeException("执行查询失败: " + sql, e);
        }
    }

    public static void executeSql(DataSource dataSource, String sql)
    {
        try (Connection connection = dataSource.getConnection();
             Statement stmt = connection.createStatement())
        {
            String url = connection.getMetaData().getURL();
            log.info("executeSql,url:{},sql:\n{}", url, sql);
            stmt.execute(sql);
        } catch (SQLException e)
        {
            throw new RuntimeException(e);
        }
    }

    private static <T> T wrapHandler(ExceptionalFunction<ResultSet, T> handler, ResultSet rs)
    {
        try
        {
            return handler.handle(rs);
        } catch (Exception e)
        {
            throw new RuntimeException("ResultSet 处理失败", e);
        }
    }

    private static <T> void wrapConsumer(ExceptionalConsumer<T> consumer, T t)
    {
        try
        {
            consumer.handle(t);
        } catch (Exception e)
        {
            throw new RuntimeException("ResultSet 处理失败", e);
        }
    }

    @FunctionalInterface
    public interface ExceptionalFunction<T, R>
    {
        R handle(T t) throws Exception;
    }

    @FunctionalInterface
    public interface ExceptionalConsumer<T>
    {
        void handle(T t) throws Exception;
    }

}
