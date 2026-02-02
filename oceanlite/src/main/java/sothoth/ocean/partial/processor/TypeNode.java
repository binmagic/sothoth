package sothoth.ocean.partial.processor;

import javax.lang.model.type.TypeMirror;

public class TypeNode
{
    public TypeMirror mirror;
    public boolean isMap;

    // 仅当 isMap=true
    public TypeNode valueNode;
}