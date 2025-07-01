package sothoth.tools.db.mysql.impl;

import sothoth.tools.db.TableColumn;
import sothoth.tools.db.column.ColumnAttr;

import static sothoth.tools.db.GrammarConstant.AUTO_INCREMENT;
import static sothoth.tools.db.GrammarConstant.SPACE;

public class IntegerTranslator extends AbstractTranslator
{

    @Override
    public void appendAttr(StringBuilder sb, TableColumn tableColumn)
    {
        ColumnAttr attr = tableColumn.getAttr();
        if (attr == null)
        {
            return;
        }
        if (attr.autoIncrement())
        {
            sb.append(AUTO_INCREMENT).append(SPACE);
        }
    }
}