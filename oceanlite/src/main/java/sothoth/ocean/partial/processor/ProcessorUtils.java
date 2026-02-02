package sothoth.ocean.partial.processor;

import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.Elements;
import javax.lang.model.util.Types;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Map;

public class ProcessorUtils
{

    private Elements elementUtils;
    private Types typeUtils;

    public ProcessorUtils(Types typeUtils, Elements elementUtils)
    {
        this.typeUtils = typeUtils;
        this.elementUtils = elementUtils;
    }

    public boolean isSetter(ExecutableElement m)
    {
        return m.getSimpleName().toString().startsWith("set") && m.getParameters().size() == 1 && m.getModifiers().contains(Modifier.PUBLIC);
    }

    public boolean isTracked(VariableElement f)
    {
        return isPojo(f.asType()) || isMap(f.asType());
    }

    public boolean isMap(TypeMirror type)
    {
        if (type.getKind() != TypeKind.DECLARED)
        {
            return false;
        }

        DeclaredType declared = (DeclaredType)type;
        TypeElement element = (TypeElement)declared.asElement();

        // 必须是 java.util.Map
        if (!isSameType(element, Map.class))
        {
            return false;
        }

        // 必须是 Map<K, V>
        List<? extends TypeMirror> args = declared.getTypeArguments();
        if (args.size() != 2)
        {
            return false;
        }

        return true;
    }

    public boolean isString(TypeMirror type)
    {
        return type.getKind() == TypeKind.DECLARED && isSameType((TypeElement)((DeclaredType)type).asElement(), String.class);
    }

    public boolean isPojo(TypeMirror type)
    {
        if (type.getKind() != TypeKind.DECLARED)
        {
            return false;
        }

        DeclaredType declared = (DeclaredType)type;
        TypeElement element = (TypeElement)declared.asElement();

        // 排除 java.lang.*
        if (isInPackage(element, "java.lang"))
        {
            return false;
        }

        // 排除 Number / Boolean / Enum
        if (isAssignableTo(element, Number.class) || isAssignableTo(element, Boolean.class) || element.getKind() == ElementKind.ENUM)
        {
            return false;
        }

        // 排除常见 JDK 时间类型
        if (isInPackage(element, "java.time") || isAssignableTo(element, Date.class))
        {
            return false;
        }

        // 排除集合类型
        if (isAssignableTo(element, Collection.class) || isAssignableTo(element, Map.class))
        {
            return false;
        }

        // 必须是 class（不是 interface / annotation）
        if (element.getKind() != ElementKind.CLASS)
        {
            return false;
        }

        // 建议要求有无参构造（可选，但强烈推荐）
        return hasNoArgsConstructor(element);
    }

    public boolean isAssignableTo(TypeElement element, Class<?> clazz)
    {
        TypeMirror target = elementUtils.getTypeElement(clazz.getCanonicalName()).asType();

        return typeUtils.isAssignable(element.asType(), target);
    }

    public boolean isSameType(TypeElement element, Class<?> clazz)
    {
        TypeMirror target = elementUtils.getTypeElement(clazz.getCanonicalName()).asType();

        return typeUtils.isSameType(element.asType(), target);
    }

    public boolean isInPackage(TypeElement element, String pkgPrefix)
    {
        String qn = element.getQualifiedName().toString();
        return qn.startsWith(pkgPrefix + ".");
    }

    public boolean hasNoArgsConstructor(TypeElement element)
    {
        for (Element e : element.getEnclosedElements())
        {
            if (e.getKind() == ElementKind.CONSTRUCTOR)
            {
                ExecutableElement c = (ExecutableElement)e;
                if (c.getParameters().isEmpty())
                {
                    return true;
                }
            }
        }
        return false;
    }

    public TypeNode parseTypeNode(TypeMirror mirror)
    {
        if (isMap(mirror))
        {
            DeclaredType dt = (DeclaredType)mirror;
            TypeMirror value = dt.getTypeArguments().get(1);

            TypeNode node = new TypeNode();
            node.mirror = mirror;
            node.isMap = true;
            node.valueNode = parseTypeNode(value);
            return node;
        }
        else
        {
            TypeNode node = new TypeNode();
            node.mirror = mirror;
            node.isMap = false;
            return node;
        }
    }
}
