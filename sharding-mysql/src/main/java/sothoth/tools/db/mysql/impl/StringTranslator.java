package sothoth.tools.db.mysql.impl;

import meta.common.util.StringUtils;
import sothoth.tools.db.TableColumn;
import sothoth.tools.db.column.ColumnAttr;

import static sothoth.tools.db.GrammarConstant.CHARACTER;
import static sothoth.tools.db.GrammarConstant.COLLATE;
import static sothoth.tools.db.GrammarConstant.SET;
import static sothoth.tools.db.GrammarConstant.SPACE;

public class StringTranslator extends AbstractTranslator
{
    @Override
    public void appendAttr(StringBuilder sb, TableColumn tableColumn)
    {
        ColumnAttr attr = tableColumn.getAttr();
        if (attr == null)
        {
            return;
        }
        if (StringUtils.isNotEmpty(attr.characterSet()))
        {
            sb.append(CHARACTER).append(SPACE).append(SET).append(SPACE).append(attr.characterSet()).append(SPACE);
        }
        if (StringUtils.isNotEmpty(attr.collate()))
        {
            sb.append(COLLATE).append(SPACE).append(attr.collate()).append(SPACE);
        }
    }
}
