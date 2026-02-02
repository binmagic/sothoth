package sothoth.ocean.partial.processor;

import com.google.auto.service.AutoService;
import com.squareup.javapoet.ClassName;
import com.squareup.javapoet.FieldSpec;
import com.squareup.javapoet.JavaFile;
import com.squareup.javapoet.MethodSpec;
import com.squareup.javapoet.ParameterSpec;
import com.squareup.javapoet.ParameterizedTypeName;
import com.squareup.javapoet.TypeName;
import com.squareup.javapoet.TypeSpec;
import sothoth.ocean.partial.annotation.PartialTracked;
import sothoth.ocean.repository.PartialUpdate;

import javax.annotation.processing.AbstractProcessor;
import javax.annotation.processing.ProcessingEnvironment;
import javax.annotation.processing.Processor;
import javax.annotation.processing.RoundEnvironment;
import javax.annotation.processing.SupportedAnnotationTypes;
import javax.annotation.processing.SupportedSourceVersion;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.ElementFilter;
import javax.lang.model.util.Elements;
import javax.lang.model.util.Types;
import javax.tools.Diagnostic;
import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@AutoService(Processor.class)
@SupportedAnnotationTypes("sothoth.ocean.partial.annotation.PartialTracked")
@SupportedSourceVersion(SourceVersion.RELEASE_11)
public class PartialTrackedProcessor extends AbstractProcessor
{
    private static final ClassName PATH_BUILDER = ClassName.get(PathBuilder.class);
    private static final ClassName TRACKED_MAP = ClassName.get(TrackedMap.class);
    private static final ClassName PARTIAL_UPDATE = ClassName.get(PartialUpdate.class);

    private Elements elementUtils;
    private Types typeUtils;

    private ProcessorUtils processorUtils;
    private final Set<String> generated = new HashSet<>();

    @Override
    public synchronized void init(ProcessingEnvironment processingEnv)
    {
        super.init(processingEnv);
        this.elementUtils = processingEnv.getElementUtils();
        this.typeUtils = processingEnv.getTypeUtils();
        this.processorUtils = new ProcessorUtils(typeUtils, elementUtils);
    }

    @Override
    public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment env)
    {
        for (Element e : env.getElementsAnnotatedWith(PartialTracked.class))
        {
            if (e.getKind() != ElementKind.CLASS)
            {
                continue;
            }
            processingEnv.getMessager().printMessage(Diagnostic.Kind.NOTE, "Processing class: " + e.getSimpleName());
            TypeElement type = (TypeElement)e;
            generateSubclass(type);
        }
        return true;
    }

    private void generateSubclass(TypeElement type)
    {
        final String pkg = processingEnv.getElementUtils().getPackageOf(type).getQualifiedName().toString();
        final String origin = type.getSimpleName().toString();
        final String genName = origin + "Partial";

        TypeSpec.Builder clsBuilder = TypeSpec.classBuilder(genName).addModifiers(Modifier.PUBLIC);
        // 增量数据
        TypeName partialType = addPartialUpdate(clsBuilder, type);
        // 构造方法
        MethodSpec.Builder rootConstructBuilder = MethodSpec.constructorBuilder().addModifiers(Modifier.PUBLIC)
                                                          .addParameter(ParameterSpec.builder(ClassName.get(Object.class), "id").build())
                                                          .addStatement("partialUpdate = new $T(id, $T.class)", partialType, TypeName.get(type.asType()));

        processFields(clsBuilder, rootConstructBuilder, type);

        clsBuilder.addMethod(rootConstructBuilder.build());

        JavaFile file = JavaFile.builder(pkg, clsBuilder.build()).build();
        try
        {
            file.writeTo(processingEnv.getFiler());
        }
        catch (IOException ex)
        {
            throw new RuntimeException(ex);
        }
    }

    private TypeName addPartialUpdate(TypeSpec.Builder builder, TypeElement type)
    {
        TypeName partialType = ParameterizedTypeName.get(PARTIAL_UPDATE, TypeName.get(type.asType()));
        // partialUpdate对象, get方法
        FieldSpec trackerField = FieldSpec.builder(partialType, "partialUpdate", Modifier.PRIVATE).build();
        builder.addField(trackerField);

        MethodSpec getPartialUpdate = MethodSpec.methodBuilder("getPartialUpdate").addModifiers(Modifier.PUBLIC).returns(partialType)
                                              .addStatement("return partialUpdate").build();
        builder.addMethod(getPartialUpdate);

        FieldSpec pathField = FieldSpec.builder(String.class, "path", Modifier.PRIVATE, Modifier.FINAL).initializer("$S", "").build();
        builder.addField(pathField);
        return partialType;
    }

    private void addGetMethod(TypeSpec.Builder builder, String field, TypeName type)
    {
        String getName = "get" + Character.toUpperCase(field.charAt(0)) + field.subSequence(1, field.length());
        MethodSpec getMethod = MethodSpec.methodBuilder(getName).addModifiers(Modifier.PUBLIC).returns(type).addStatement("return $N", field).build();
        builder.addMethod(getMethod);
    }

    private void addSetMethod(TypeSpec.Builder builder, VariableElement field)
    {
        String methodName =
                "set" + Character.toUpperCase(field.getSimpleName().charAt(0)) + field.getSimpleName().subSequence(1, field.getSimpleName().length());
        TypeName paramType = TypeName.get(field.asType());
        String paramName = field.getSimpleName().toString();

        MethodSpec setMethod = MethodSpec.methodBuilder(methodName).addModifiers(Modifier.PUBLIC).returns(TypeName.VOID).addParameter(paramType, paramName)
                                       .addStatement("partialUpdate.set($T.buildPath(path, $S), $N)", PATH_BUILDER, field.getSimpleName(), paramName).build();
        builder.addMethod(setMethod);
    }

    private void processFields(TypeSpec.Builder builder, MethodSpec.Builder constructMethod, TypeElement typeElement)
    {
        // 筛选出所有的fields
        List<VariableElement> fields = ElementFilter.fieldsIn(typeElement.getEnclosedElements());
        // 添加父类中的所有字段
        TypeElement currentType = typeElement;
        while (currentType.getSuperclass() != null && !currentType.getSuperclass().toString().equals(Object.class.getName()))
        {
            currentType = (TypeElement)typeUtils.asElement(currentType.getSuperclass());
            fields.addAll(ElementFilter.fieldsIn(currentType.getEnclosedElements()));
        }

        for (VariableElement field : fields)
        {
            addSetMethod(builder, field);
            TypeMirror typeMirror = field.asType();

            if (processorUtils.isMap(typeMirror))
            {
                addMap(builder, constructMethod, field);
            }
            else if (processorUtils.isPojo(typeMirror))
            {
                TypeName proxyTypeName = buildProxy(field.asType());
                builder.addField(FieldSpec.builder(proxyTypeName, field.getSimpleName().toString(), Modifier.PRIVATE).build());
                addGetMethod(builder, field.getSimpleName().toString(), proxyTypeName);

                constructMethod.addStatement("$N = new $T($T.buildPath(path, $S), partialUpdate)", field.getSimpleName().toString(), proxyTypeName,
                                             PATH_BUILDER, field.getSimpleName());
            }
        }
    }

    private TypeName buildProxy(TypeMirror typeMirror)
    {
        TypeElement typeElement = (TypeElement)((DeclaredType)typeMirror).asElement();
        String pkg = processingEnv.getElementUtils().getPackageOf(typeElement).getQualifiedName().toString();
        // 生成proxy类
        DeclaredType declared = (DeclaredType)typeMirror;
        TypeElement element = (TypeElement)declared.asElement();
        String proxyClassName = element.getSimpleName() + "Proxy";
        TypeName proxyTypeName = ClassName.get(pkg, proxyClassName);

        // 重复添加检查
        if (generated.contains(proxyTypeName.toString()))
        {
            return proxyTypeName;
        }
        generated.add(proxyTypeName.toString());

        // 创建proxy类
        TypeSpec.Builder proxyBuilder = TypeSpec.classBuilder(proxyClassName).addModifiers(Modifier.PUBLIC);

        // 初始化path和partialUpdate字段
        FieldSpec pathField = FieldSpec.builder(String.class, "path", Modifier.PRIVATE, Modifier.FINAL).build();
        proxyBuilder.addField(pathField);
        FieldSpec partialField = FieldSpec.builder(PARTIAL_UPDATE, "partialUpdate", Modifier.PRIVATE, Modifier.FINAL).build();
        proxyBuilder.addField(partialField);
        MethodSpec.Builder constructBuilder = MethodSpec.constructorBuilder().addModifiers(Modifier.PUBLIC).addParameter(String.class, "path")
                                                      .addParameter(PARTIAL_UPDATE, "partialUpdate").addStatement("this.path = path")
                                                      .addStatement("this.partialUpdate = partialUpdate");

        // 处理子字段
        processFields(proxyBuilder, constructBuilder, element);
        proxyBuilder.addMethod(constructBuilder.build());

        // 创建file
        JavaFile proxyFile = JavaFile.builder(pkg, proxyBuilder.build()).build();
        try
        {
            proxyFile.writeTo(processingEnv.getFiler());
        }
        catch (IOException ex)
        {
            throw new RuntimeException(ex);
        }
        return proxyTypeName;
    }

    private void addMap(TypeSpec.Builder builder, MethodSpec.Builder constructMethod, VariableElement field)
    {
        TypeMirror typeMirror = field.asType();

        TypeNode typeNode = processorUtils.parseTypeNode(typeMirror);

        TypeName mapType = trackedMapType(typeNode);
        TypeSpec typeSpec = buildTrackedMap(typeNode, String.format("PathBuilder.buildPath(this.path, \"%s\")", field.getSimpleName()));

        builder.addField(FieldSpec.builder(mapType, field.getSimpleName().toString(), Modifier.PRIVATE).build());

        addGetMethod(builder, field.getSimpleName().toString(), mapType);
        constructMethod.addStatement("$N = $L", field.getSimpleName().toString(), typeSpec);

    }

    public TypeSpec buildTrackedMap(TypeNode node, String pathExpr)
    {
        MethodSpec newInstance;
        if (node.valueNode.isMap)
        {
            TypeSpec childMap = buildTrackedMap(node.valueNode, "PathBuilder.buildPath(this.path, String.valueOf(key))");
            newInstance = methodReturning(node, childMap);
        }
        else
        {
            newInstance = methodReturningProxy(node);
        }
        return TypeSpec.anonymousClassBuilder("$L, partialUpdate", pathExpr).superclass(trackedMapType(node)).addMethod(newInstance).build();
    }

    private MethodSpec methodReturning(TypeNode typeNode, TypeSpec childMap)
    {
        TypeName mapType = trackedMapType(typeNode.valueNode);
        return MethodSpec.methodBuilder("newInstance").addAnnotation(Override.class).addModifiers(Modifier.PROTECTED).returns(mapType)
                       .addParameter(String.class, "key").addStatement("return $L", childMap).build();
    }

    private MethodSpec methodReturningProxy(TypeNode node) {
        DeclaredType declared = (DeclaredType) node.mirror;
        List<? extends TypeMirror> args = declared.getTypeArguments();
        TypeName keyType = ClassName.get(args.get(0));


        TypeNode valueNode = node.valueNode;
        if (processorUtils.isPojo(valueNode.mirror)) {
            TypeName proxyName = buildProxy(valueNode.mirror);
            return MethodSpec.methodBuilder("newInstance")
                           .addAnnotation(Override.class)
                           .addModifiers(Modifier.PROTECTED)
                           .returns(proxyName)
                           .addParameter(keyType, "key")
                           .addStatement(
                                   "return new $T($T.buildPath(this.path, String.valueOf(key)), partialUpdate)",
                                   proxyName,
                                   PATH_BUILDER
                           )
                           .build();
        } else {
            return MethodSpec.methodBuilder("newInstance")
                           .addAnnotation(Override.class)
                           .addModifiers(Modifier.PROTECTED)
                           .returns(ClassName.get(valueNode.mirror))
                           .addParameter(keyType, "key")
                           .addStatement("throw new $T($S)",
                                         ClassName.get(RuntimeException.class),
                                         "Unsupported type for TrackedMap: " + valueNode.mirror.toString())
                           .build();
        }
    }

    private TypeName trackedMapType(TypeNode node)
    {
        DeclaredType declared = (DeclaredType)node.mirror;
        List<? extends TypeMirror> args = declared.getTypeArguments();
        TypeName keyType = ClassName.get(args.get(0));
        TypeName valueType = ClassName.get(args.get(1));
        TypeName proxyValueType;
        if (node.valueNode.isMap)
        {
            proxyValueType = trackedMapType(node.valueNode);
        }
        else
        {
            if (processorUtils.isPojo(args.get(1)))
            {
                proxyValueType = buildProxy(args.get(1));
            }
            else
            {
                proxyValueType = ClassName.get(args.get(1));
            }
        }
        return ParameterizedTypeName.get(TRACKED_MAP, keyType, valueType, proxyValueType);
    }
}
