package sothoth.tools.db.mysql.impl;

import meta.common.util.StringUtils;
import sothoth.tools.db.TableColumn;
import sothoth.tools.db.column.ColumnAttr;
import sothoth.tools.db.mysql.ColumnTranslator;

import static sothoth.tools.db.GrammarConstant.BACKTICK;
import static sothoth.tools.db.GrammarConstant.COMMENT;
import static sothoth.tools.db.GrammarConstant.DEFAULT;
import static sothoth.tools.db.GrammarConstant.NOT;
import static sothoth.tools.db.GrammarConstant.NULL;
import static sothoth.tools.db.GrammarConstant.SINGLE_QUOTE;
import static sothoth.tools.db.GrammarConstant.SPACE;

public abstract class AbstractTranslator implements ColumnTranslator
{

    /**
     * 添加TYPE
     *
     * @param sb          StringBuilder
     * @param tableColumn 表字段
     */
    public void appendColumnType(StringBuilder sb, TableColumn tableColumn)
    {
        sb.append(tableColumn.getType()).append(SPACE);
    }

    /**
     * 添加field
     *
     * @param sb          StringBuilder
     * @param tableColumn 表字段
     */
    public void appendColumnName(StringBuilder sb, TableColumn tableColumn)
    {
        sb.append(BACKTICK).append(tableColumn.getName()).append(BACKTICK).append(SPACE);
    }

    /**
     * 添加COMMENT
     *
     * @param sb          StringBuilder
     * @param tableColumn 表字段
     */
    public void appendCommentAttr(StringBuilder sb, TableColumn tableColumn)
    {
        ColumnAttr attr = tableColumn.getAttr();
        if (attr == null)
        {
            return;
        }
        if (StringUtils.isNotBlank(attr.comment()))
        {
            sb.append(COMMENT).append(SPACE).append(SINGLE_QUOTE).append(attr.comment()).append(SINGLE_QUOTE);
        }
    }

    public void appendNullable(StringBuilder sb, TableColumn tableColumn)
    {
        ColumnAttr attr = tableColumn.getAttr();
        if (attr == null)
        {
            return;
        }
        if (attr.nullable())
        {
            sb.append(NULL).append(SPACE);
        } else
        {
            sb.append(NOT).append(SPACE).append(NULL).append(SPACE);
        }
    }

    public void appendDefaultValue(StringBuilder sb, TableColumn tableColumn)
    {
        ColumnAttr attr = tableColumn.getAttr();
        if (attr == null)
        {
            return;
        }
        if (StringUtils.isNotBlank(attr.defaultValue()))
        {
            sb.append(DEFAULT).append(SPACE).append(SINGLE_QUOTE).append(attr.defaultValue()).append(SINGLE_QUOTE).append(SPACE);
        }
    }

    @Override
    public final String translateColumnInCreateTable(TableColumn tableColumn)
    {
        StringBuilder sb = new StringBuilder(128);
        appendColumnName(sb, tableColumn);
        appendColumnType(sb, tableColumn);
        appendDefaultValue(sb, tableColumn);
        appendAttr(sb, tableColumn);
        appendNullable(sb, tableColumn);
        appendCommentAttr(sb, tableColumn);
        return sb.toString();
    }

    public void appendAttr(StringBuilder sb, TableColumn tableColumn)
    {
    }

}
