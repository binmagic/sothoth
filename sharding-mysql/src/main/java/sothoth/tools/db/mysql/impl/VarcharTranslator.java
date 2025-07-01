package sothoth.tools.db.mysql.impl;

import sothoth.tools.db.TableColumn;
import sothoth.tools.db.column.ColumnAttr;

import static sothoth.tools.db.GrammarConstant.DEFAULT_CHARACTER_MAXIMUM_LENGTH;
import static sothoth.tools.db.GrammarConstant.LEFT_PARENTHESIS_SYMBOL;
import static sothoth.tools.db.GrammarConstant.RIGHT_PARENTHESIS_SYMBOL;
import static sothoth.tools.db.GrammarConstant.SPACE;

/**
 * varchar类型字段翻译器,需要声明字段长度,所以需要拆出来
 */
public class VarcharTranslator extends StringTranslator
{

    @Override
    public void appendColumnType(StringBuilder sb, TableColumn tableColumn)
    {
        ColumnAttr attr = tableColumn.getAttr();
        int len = attr == null || attr.length() <= 0 ? DEFAULT_CHARACTER_MAXIMUM_LENGTH : attr.length();
        sb.append(tableColumn.getType()).append(LEFT_PARENTHESIS_SYMBOL).append(len).append(RIGHT_PARENTHESIS_SYMBOL)
            .append(SPACE);
    }

}
