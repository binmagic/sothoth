package sothoth.ocean.repository;

import com.google.common.collect.Lists;
import meta.common.type.ResolvableType;
import meta.common.type.bean.BeanInfo;
import meta.common.util.ObjectUtils;
import meta.common.util.SpiLoader;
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
    public static final String TO_STRING = "toString";

    public static <K, T> Repository<K, T> newProxy(Configuration configuration, Class<? extends Repository> interfaceType)
    {
        ResolvableType resolvableType = ResolvableType.forGenericClass(interfaceType).as(Repository.class);
        ResolvableType idResolvableType = resolvableType.getGeneric(0);
        ResolvableType entityResolvableType = resolvableType.getGeneric(1);
        return newProxy(configuration, idResolvableType.resolve(), entityResolvableType.resolve(), interfaceType);
    }

    /**
     * 将通用仓库封装成指定类型
     */
    public static <K, T> Repository<K, T> newProxy(Configuration configuration, Class<?> idType, Class<?> entityType,
            Class<? extends Repository> interfaceType)
    {
        Validators.requireNotNull(idType, "idType is not found!");
        Validators.requireNotNull(idType, "targetType is not found!");

        EntityMeta entityMeta = new SampleEntityMeta(idType, entityType);
        List<EntityParser> parsers = SpiLoader.loadInstances(EntityParser.class);
        for (EntityParser parser : parsers)
        {
            entityMeta = parser.parse(entityMeta, entityType);
            Validators.requireNotNull(entityMeta, "entity type %s not satisfy!", entityType);
        }

        RepositoryInvoker invoker = RepositoryInvokerFactory.getInvoker(configuration);
        CommonRepository commonRepository = buildCommonRepository(interfaceType, entityMeta, invoker);
        if (commonRepository == null)
        {
            throw new RuntimeException("build common repository failed, interface type is " + interfaceType);
        }

        @SuppressWarnings("unchecked") Repository<K, T> repository = (Repository<K, T>)Proxy.newProxyInstance(getClassLoader(), new Class[] {interfaceType},
                new InvocationHandler()
                {
                    @SuppressWarnings("unchecked")
                    @Override
                    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable
                    {
                        String methodName = method.getName();
                        if (ObjectUtils.nullSafeEquals(SAVE_NAME, methodName) && isArgsCount(args, 2))
                        {
                            if (args[1] instanceof PartialUpdate)
                            {
                                commonRepository.save(args[0], (PartialUpdate<Object>)args[1]);
                                return null;
                            }
                            commonRepository.save(args[0], args[1]);
                            return null;
                        }

                        if (ObjectUtils.nullSafeEquals(GET_NAME, methodName) && isArgsCount(args, 1))
                        {
                            return commonRepository.get(args[0]);
                        }

                        if (ObjectUtils.nullSafeEquals(DELETE_NAME, methodName) && isArgsCount(args, 1))
                        {
                            commonRepository.delete(args[0]);
                            return null;
                        }

                        if (ObjectUtils.nullSafeEquals(COUNT_NAME, methodName) && isArgsCount(args, 0))
                        {
                            return commonRepository.count();
                        }

                        if (ObjectUtils.nullSafeEquals(LIST_NAME, methodName) && isArgsCount(args, 0))
                        {
                            return commonRepository.list();
                        }

                        return method.invoke(commonRepository, args);
                    }
                });
        return repository;
    }

    private static boolean isArgsCount(Object[] args, int count)
    {
        return argsNum(args) == count;
    }

    private static int argsNum(Object[] args)
    {
        return args != null ? args.length : 0;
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

    /**
     * 循环通过{@link ServiceLoader}查找指定的 {@link CommonRepository},选择最合适的一个。
     * <p/>
     * 比如： FriendRepository -> HashRepository -> Repository, 会先尝试查找HashRepository实现版本的，如果找不到则会在查找Repository版本的实现
     */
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

        if (!candidates.isEmpty())
        {
            int size = candidates.size();
            if (size > 1)
            {
                throw new RuntimeException("duplicate common repository found " + candidates);
            }

            CommonRepository repository = candidates.get(0);
            return repository.getClass();
        }

        if (Repository.class.equals(interfaceType))
        {
            return null;
        }

        Class<?> superClass = interfaceType.getSuperclass();
        if (superClass != null && Repository.class.isAssignableFrom(superClass))
        {
            Class<? extends CommonRepository> targetType = findCommonRepositoryTypeFromServiceLoader(superClass);
            if (targetType != null)
            {
                return targetType;
            }
        }

        for (Class<?> superInterface : interfaceType.getInterfaces())
        {
            if (Repository.class.isAssignableFrom(superInterface))
            {
                Class<? extends CommonRepository> targetType = findCommonRepositoryTypeFromServiceLoader(superInterface);
                if (targetType != null)
                {
                    return targetType;
                }
            }
        }
        return null;

    }
}
