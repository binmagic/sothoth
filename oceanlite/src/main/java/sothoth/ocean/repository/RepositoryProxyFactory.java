package sothoth.ocean.repository;

import com.google.common.collect.Lists;
import meta.common.type.ResolvableType;
import meta.common.type.bean.BeanInfo;
import meta.common.util.ObjectUtils;
import meta.common.util.debug.Validators;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Iterator;
import java.util.List;
import java.util.ServiceLoader;

public class RepositoryProxyFactory
{
    public static final String SAVE_NAME = "save";
    public static final String GET_NAME = "get";
    public static final String DELETE_NAME = "delete";
    public static final String COUNT_NAME = "count";
    public static final String LIST_NAME = "list";

    public static final String EQUALS = "equals";
    public static final String HASH_CODE = "hashCode";

    public static <ID, T> Repository<ID, T> newProxy(Configuration configuration, Class<? extends Repository<ID, T>> interfaceType)
    {
        ResolvableType resolvableType = ResolvableType.forClass(interfaceType);
        ResolvableType idResolvableType = resolvableType.getGeneric(0);
        ResolvableType entityResolvableType = resolvableType.getGeneric(1);
        return newProxy(configuration, idResolvableType.resolve(), entityResolvableType.resolve(), interfaceType);
    }

    /**
     * 将通用仓库封装成指定类型
     */
    public static <ID, T> Repository<ID, T> newProxy(Configuration configuration, Class<?> idType, Class<?> entityType, Class<? extends Repository<ID, T>> interfaceType)
    {
        Validators.requireNotNull(idType, "idType is not found!");
        Validators.requireNotNull(idType, "targetType is not found!");

        EntityMeta entityMeta = new SampleEntityMeta(idType, entityType);
        RepositoryInvoker invoker = RepositoryInvokerFactory.getInvoker(configuration);

        CommonRepository commonRepository = buildCommonRepository(interfaceType, entityMeta, invoker);
        if (commonRepository == null)
        {
            throw new RuntimeException("build common repository failed, interface type is " + interfaceType);
        }

        @SuppressWarnings("unchecked") Repository<ID, T> repository = (Repository<ID, T>)Proxy.newProxyInstance(getClassLoader(), new Class[] {interfaceType},
                new InvocationHandler()
                {
                    @Override
                    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable
                    {
                        String methodName = method.getName();
                        if (ObjectUtils.nullSafeEquals(SAVE_NAME, methodName) && args.length == 2)
                        {
                            commonRepository.save(args[0], args[1]);
                            return null;
                        }

                        if (ObjectUtils.nullSafeEquals(GET_NAME, methodName) && args.length == 1)
                        {
                            return commonRepository.get(args[0]);
                        }

                        if (ObjectUtils.nullSafeEquals(DELETE_NAME, methodName) && args.length == 1)
                        {
                            commonRepository.delete(args[0]);
                            return null;
                        }

                        if (ObjectUtils.nullSafeEquals(COUNT_NAME, methodName) && args.length == 0)
                        {
                            return commonRepository.count();
                        }

                        if (ObjectUtils.nullSafeEquals(LIST_NAME, methodName) && args.length == 0)
                        {
                            return commonRepository.list();
                        }

                        if (ObjectUtils.nullSafeEquals(EQUALS, methodName) && args.length == 1)
                        {
                            return proxy.equals(args[0]);
                        }

                        if (ObjectUtils.nullSafeEquals(HASH_CODE, methodName) && args.length == 0)
                        {
                            return proxy.hashCode();
                        }

                        return method.invoke(commonRepository, args);
                    }
                });
        return repository;
    }

    private static ClassLoader getClassLoader()
    {
        return RepositoryInvokerFactory.class.getClassLoader();
    }

    private static CommonRepository buildCommonRepository(Class<?> interfaceType, EntityMeta entityMeta, RepositoryInvoker invoker)
    {
        Class<? extends CommonRepository> repositoryType = findCommonRepositoryTypeFromServiceLoader(interfaceType);
        if (repositoryType == null)
        {
            repositoryType = SampleRepository.class;
        }

        BeanInfo beanInfo = BeanInfo.from(repositoryType);
        CommonRepository repository = beanInfo.newBean();
        if (repository == null)
        {
            return null;
        }

        repository.init(invoker, entityMeta);
        return repository;
    }

    private static Class<? extends CommonRepository> findCommonRepositoryTypeFromServiceLoader(Class<?> interfaceType)
    {
        List<CommonRepository> candidates = Lists.newArrayList();
        ServiceLoader<?> serviceLoader = ServiceLoader.load(interfaceType);
        Iterator<?> iterator = serviceLoader.iterator();
        while (iterator.hasNext())
        {
            Object candidate = iterator.next();
            if (candidate instanceof CommonRepository)
            {
                candidates.add((CommonRepository)candidate);
            }
        }

        if (candidates.isEmpty())
        {
            return null;
        }

        int size = candidates.size();
        if (size > 1)
        {
            throw new RuntimeException("duplicate common repository found " + candidates);
        }

        CommonRepository repository = candidates.get(0);
        return repository.getClass();
    }
}
