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
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.ServiceLoader;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class RepositoryProxyFactory
{
    public static final String SAVE_NAME = "save";
    public static final String GET_NAME = "get";
    public static final String MGET_NAME = "mGet";
    public static final String DELETE_NAME = "delete";
    public static final String COUNT_NAME = "count";
    public static final String LIST_NAME = "list";
    public static final String DROP_TABLE_NAME = "dropTable";

    public static final String EQUALS = "equals";
    public static final String HASH_CODE = "hashCode";
    public static final String TO_STRING = "toString";

    private static final MethodInvokerFactory DEFAULT_METHOD_INVOKER_FACTORY = new DefaultMethodInvokerFactory();
    private static final List<MethodInvokerFactory> METHOD_INVOKER_FACTORIES = Lists.newArrayList();
    private static final Map<Class<?>, Map<Method, MethodInvoker>> INTERFACE_TO_M_INVOKER_MAP = new ConcurrentHashMap<>();

    static
    {
        registerMethodInvokerFactory(new SaveMethodInvokerFactory1());
        registerMethodInvokerFactory(new SaveMethodInvokerFactory2());
        registerMethodInvokerFactory(new GetMethodInvokerFactory());
        registerMethodInvokerFactory(new MGetMethodInvokerFactory1());
        registerMethodInvokerFactory(new MGetMethodInvokerFactory2());
        registerMethodInvokerFactory(new DeleteMethodInvokerFactory());
        registerMethodInvokerFactory(new CountMethodInvokerFactory());
        registerMethodInvokerFactory(new ListMethodInvokerFactory());
        registerMethodInvokerFactory(new DropTableMethodInvokerFactory());
        registerMethodInvokerFactory(new EqualsMethodInvokerFactory());
        registerMethodInvokerFactory(new HashCodeMethodInvokerFactory());
        registerMethodInvokerFactory(new ToStringMethodInvokerFactory());
    }

    public static void registerMethodInvokerFactory(MethodInvokerFactory factory)
    {
        METHOD_INVOKER_FACTORIES.add(factory);
    }

    private static MethodInvoker createMethodInvoker(List<CommonRepository> repositories, Method method)
    {
        String methodName = method.getName();
        Class<?>[] requiredParameterTypes = method.getParameterTypes();
        for (MethodInvokerFactory factory : METHOD_INVOKER_FACTORIES)
        {
            if (factory.check(method, methodName, requiredParameterTypes))
            {
                return factory.create(repositories, method);
            }
        }

        return DEFAULT_METHOD_INVOKER_FACTORY.create(repositories, method);
    }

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
    public static <K, T> Repository<K, T> newProxy(Configuration configuration, Class<?> idType, Class<?> entityType, Class<? extends Repository> interfaceType)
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
        List<CommonRepository> repositories = buildCommonRepository(interfaceType, entityMeta, invoker);
        if (repositories.isEmpty())
        {
            throw new RuntimeException("build common repository failed, interface type is " + interfaceType);
        }

        Map<Method, MethodInvoker> methodInvokerMap = INTERFACE_TO_M_INVOKER_MAP.computeIfAbsent(interfaceType, k -> new ConcurrentHashMap<>());
        @SuppressWarnings("unchecked") Repository<K, T> repository = (Repository<K, T>)Proxy.newProxyInstance(getClassLoader(), new Class[] {interfaceType},
                new InvocationHandler()
                {
                    @SuppressWarnings("unchecked")
                    @Override
                    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable
                    {
                        MethodInvoker methodInvoker = methodInvokerMap.computeIfAbsent(method, m -> createMethodInvoker(repositories, m));
                        if (methodInvoker == null)
                        {
                            throw new NoSuchMethodException("method:" + method.getName());
                        }
                        return methodInvoker.invoke(proxy, method, args);
                    }
                });
        return repository;
    }

    private static boolean isArgsCount(Object[] args, int count)
    {
        return argsNum(args) == count;
    }

    private static boolean isArgsTypes(Method method, Class<?>... types)
    {
        return isArgsTypes(method.getParameterTypes(), types);
    }

    private static boolean isArgsTypes(Class<?>[] requiredParameterTypes, Class<?>... types)
    {
        if (requiredParameterTypes.length != types.length)
        {
            return false;
        }

        for (int i = 0; i < requiredParameterTypes.length; i++)
        {
            if (!requiredParameterTypes[i].equals(types[i]))
            {
                return false;
            }
        }

        return true;
    }

    private static int argsNum(Object[] args)
    {
        return args != null ? args.length : 0;
    }

    private static ClassLoader getClassLoader()
    {
        return RepositoryInvokerFactory.class.getClassLoader();
    }

    private static List<CommonRepository> buildCommonRepository(Class<?> interfaceType, EntityMeta entityMeta, RepositoryInvoker invoker)
    {
        List<Class<?>> repositoryTypes = findCommonRepositoryTypeFromServiceLoader(interfaceType);
        if (repositoryTypes.isEmpty())
        {
            repositoryTypes = Lists.newArrayList(SampleRepository.class);
        }

        List<CommonRepository> repositories = new ArrayList<>();
        for (Class<?> repositoryType : repositoryTypes)
        {
            BeanInfo beanInfo = BeanInfo.from(repositoryType);
            CommonRepository repository = beanInfo.newBean();
            if (repository == null)
            {
                throw new RuntimeException("build common repository failed, interface type is " + interfaceType);
            }
            repository.init(invoker, entityMeta);
            repositories.add(repository);
        }

        return repositories;
    }

    private static List<Class<?>> findCommonRepositoryTypeFromServiceLoader(Class<?> interfaceType)
    {
        Set<Class<?>> allRepositories = recursiveFindCommonRepositoryType(interfaceType);
        return allRepositories.stream().filter(repositoryType -> {
            for (Class<?> tmpRepositoryType : allRepositories)
            {
                if (tmpRepositoryType.equals(repositoryType))
                {
                    continue;
                }

                if (repositoryType.isAssignableFrom(tmpRepositoryType))
                {
                    return false;
                }
            }
            return true;
        }).sorted((o1, o2) -> {
            if (o1.isAssignableFrom(o2))
            {
                return 1;
            }
            else if (o2.isAssignableFrom(o1))
            {
                return -1;
            }
            return 0;
        }).collect(Collectors.toList());
    }

    /**
     * 循环通过{@link ServiceLoader}查找指定的 {@link CommonRepository},选择最合适的一个。
     * <p/>
     * 比如： FriendRepository -> HashRepository -> Repository, 会先尝试查找HashRepository实现版本的，如果找不到则会在查找Repository版本的实现
     */
    private static Set<Class<?>> recursiveFindCommonRepositoryType(Class<?> interfaceType)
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
            return candidates.stream().map(CommonRepository::getClass).collect(Collectors.toSet());
        }

        if (Repository.class.equals(interfaceType))
        {
            return Collections.emptySet();
        }

        Set<Class<?>> allCandidates = new HashSet<>();
        Class<?> superClass = interfaceType.getSuperclass();
        if (superClass != null && Repository.class.isAssignableFrom(superClass))
        {
            allCandidates.addAll(recursiveFindCommonRepositoryType(superClass));
        }

        for (Class<?> superInterface : interfaceType.getInterfaces())
        {
            if (Repository.class.isAssignableFrom(superInterface))
            {
                allCandidates.addAll(recursiveFindCommonRepositoryType(superInterface));
            }
        }
        return allCandidates;
    }

    public interface MethodInvokerFactory
    {
        boolean check(Method method, String methodName, Class<?>[] requiredParameterTypes);

        MethodInvoker create(List<CommonRepository> repositories, Method method);
    }

    public interface MethodInvoker
    {
        Object invoke(Object proxy, Method method, Object[] args) throws Throwable;
    }

    private static class SaveMethodInvokerFactory1 implements MethodInvokerFactory
    {
        @Override
        public boolean check(Method method, String methodName, Class<?>[] requiredParameterTypes)
        {
            return ObjectUtils.nullSafeEquals(SAVE_NAME, methodName) && isArgsTypes(requiredParameterTypes, Object.class, Object.class);
        }

        @Override
        public MethodInvoker create(List<CommonRepository> repositories, Method method)
        {
            return new MethodInvoker()
            {
                @Override
                public Object invoke(Object proxy, Method method, Object[] args) throws Throwable
                {
                    repositories.get(0).save(args[0], args[1]);
                    return null;
                }
            };
        }
    }

    private static class SaveMethodInvokerFactory2 implements MethodInvokerFactory
    {
        @Override
        public boolean check(Method method, String methodName, Class<?>[] requiredParameterTypes)
        {
            return ObjectUtils.nullSafeEquals(SAVE_NAME, methodName) && isArgsTypes(requiredParameterTypes, Object.class, PartialUpdate.class);
        }

        @Override
        public MethodInvoker create(List<CommonRepository> repositories, Method method)
        {
            return new MethodInvoker()
            {
                @SuppressWarnings("unchecked")
                @Override
                public Object invoke(Object proxy, Method method, Object[] args) throws Throwable
                {
                    repositories.get(0).save(args[0], (PartialUpdate<Object>)args[1]);
                    return null;
                }
            };
        }
    }

    private static class GetMethodInvokerFactory implements MethodInvokerFactory
    {
        @Override
        public boolean check(Method method, String methodName, Class<?>[] requiredParameterTypes)
        {
            return ObjectUtils.nullSafeEquals(GET_NAME, methodName) && isArgsTypes(requiredParameterTypes, Object.class);
        }

        @Override
        public MethodInvoker create(List<CommonRepository> repositories, Method method)
        {
            return new MethodInvoker()
            {
                @Override
                public Object invoke(Object proxy, Method method, Object[] args) throws Throwable
                {
                    return repositories.get(0).get(args[0]);
                }
            };
        }
    }

    private static class MGetMethodInvokerFactory1 implements MethodInvokerFactory
    {
        @Override
        public boolean check(Method method, String methodName, Class<?>[] requiredParameterTypes)
        {
            return ObjectUtils.nullSafeEquals(MGET_NAME, methodName) && isArgsTypes(requiredParameterTypes, Object[].class);
        }

        @Override
        public MethodInvoker create(List<CommonRepository> repositories, Method method)
        {
            return new MethodInvoker()
            {
                @Override
                public Object invoke(Object proxy, Method method, Object[] args) throws Throwable
                {
                    return repositories.get(0).mGet((Object[])args[0]);
                }
            };
        }
    }

    private static class MGetMethodInvokerFactory2 implements MethodInvokerFactory
    {
        @Override
        public boolean check(Method method, String methodName, Class<?>[] requiredParameterTypes)
        {
            return ObjectUtils.nullSafeEquals(MGET_NAME, methodName) && isArgsTypes(requiredParameterTypes, List.class);
        }

        @Override
        public MethodInvoker create(List<CommonRepository> repositories, Method method)
        {
            return new MethodInvoker()
            {
                @SuppressWarnings("unchecked")
                @Override
                public Object invoke(Object proxy, Method method, Object[] args) throws Throwable
                {
                    return repositories.get(0).mGet((List<Object>)args[0]);
                }
            };
        }
    }

    private static class DeleteMethodInvokerFactory implements MethodInvokerFactory
    {
        @Override
        public boolean check(Method method, String methodName, Class<?>[] requiredParameterTypes)
        {
            return ObjectUtils.nullSafeEquals(DELETE_NAME, methodName) && isArgsTypes(requiredParameterTypes, Object.class);
        }

        @Override
        public MethodInvoker create(List<CommonRepository> repositories, Method method)
        {
            return new MethodInvoker()
            {
                @Override
                public Object invoke(Object proxy, Method method, Object[] args) throws Throwable
                {
                    repositories.get(0).delete(args[0]);
                    return null;
                }
            };
        }
    }

    private static class CountMethodInvokerFactory implements MethodInvokerFactory
    {
        @Override
        public boolean check(Method method, String methodName, Class<?>[] requiredParameterTypes)
        {
            return ObjectUtils.nullSafeEquals(COUNT_NAME, methodName) && isArgsCount(requiredParameterTypes, 0);
        }

        @Override
        public MethodInvoker create(List<CommonRepository> repositories, Method method)
        {
            return new MethodInvoker()
            {
                @Override
                public Object invoke(Object proxy, Method method, Object[] args) throws Throwable
                {
                    return repositories.get(0).count();
                }
            };
        }
    }

    private static class ListMethodInvokerFactory implements MethodInvokerFactory
    {
        @Override
        public boolean check(Method method, String methodName, Class<?>[] requiredParameterTypes)
        {
            return ObjectUtils.nullSafeEquals(LIST_NAME, methodName) && isArgsCount(requiredParameterTypes, 0);
        }

        @Override
        public MethodInvoker create(List<CommonRepository> repositories, Method method)
        {
            return new MethodInvoker()
            {
                @Override
                public Object invoke(Object proxy, Method method, Object[] args) throws Throwable
                {
                    return repositories.get(0).list();
                }
            };
        }
    }

    private static class DropTableMethodInvokerFactory implements MethodInvokerFactory
    {
        @Override
        public boolean check(Method method, String methodName, Class<?>[] requiredParameterTypes)
        {
            return ObjectUtils.nullSafeEquals(DROP_TABLE_NAME, methodName) && isArgsCount(requiredParameterTypes, 0);
        }

        @Override
        public MethodInvoker create(List<CommonRepository> repositories, Method method)
        {
            return new MethodInvoker()
            {
                @Override
                public Object invoke(Object proxy, Method method, Object[] args) throws Throwable
                {
                    repositories.get(0).dropTable();
                    return null;
                }
            };
        }
    }

    private static class EqualsMethodInvokerFactory implements MethodInvokerFactory
    {
        @Override
        public boolean check(Method method, String methodName, Class<?>[] requiredParameterTypes)
        {
            return ObjectUtils.nullSafeEquals(EQUALS, methodName) && isArgsCount(requiredParameterTypes, 1);
        }

        @Override
        public MethodInvoker create(List<CommonRepository> repositories, Method method)
        {
            return new MethodInvoker()
            {
                @Override
                public Object invoke(Object proxy, Method method, Object[] args) throws Throwable
                {
                    return method.invoke(repositories.get(0), args);
                }
            };
        }
    }

    private static class HashCodeMethodInvokerFactory implements MethodInvokerFactory
    {
        @Override
        public boolean check(Method method, String methodName, Class<?>[] requiredParameterTypes)
        {
            return ObjectUtils.nullSafeEquals(HASH_CODE, methodName) && isArgsCount(requiredParameterTypes, 0);
        }

        @Override
        public MethodInvoker create(List<CommonRepository> repositories, Method method)
        {
            return new MethodInvoker()
            {
                @Override
                public Object invoke(Object proxy, Method method, Object[] args) throws Throwable
                {
                    return method.invoke(repositories.get(0), args);
                }
            };
        }
    }

    private static class ToStringMethodInvokerFactory implements MethodInvokerFactory
    {
        @Override
        public boolean check(Method method, String methodName, Class<?>[] requiredParameterTypes)
        {
            return ObjectUtils.nullSafeEquals(TO_STRING, methodName) && isArgsCount(requiredParameterTypes, 0);
        }

        @Override
        public MethodInvoker create(List<CommonRepository> repositories, Method method)
        {
            return new MethodInvoker()
            {
                @Override
                public Object invoke(Object proxy, Method method, Object[] args) throws Throwable
                {
                    return method.invoke(repositories.get(0), args);
                }
            };
        }
    }

    private static class DefaultMethodInvokerFactory implements MethodInvokerFactory
    {
        @Override
        public boolean check(Method method, String methodName, Class<?>[] requiredParameterTypes)
        {
            return true;
        }

        @Override
        public MethodInvoker create(List<CommonRepository> repositories, Method method)
        {
            CommonRepository targetRepository = resolveTargetRepository(method, repositories);
            return new MethodInvoker()
            {
                @Override
                public Object invoke(Object proxy, Method method, Object[] args) throws Throwable
                {
                    if (targetRepository == CommonRepository.EMPTY)
                    {
                        throw new NoSuchMethodException("method:" + method.getName());
                    }

                    return method.invoke(targetRepository, args);
                }
            };
        }

        private CommonRepository resolveTargetRepository(Method method, List<CommonRepository> repositories)
        {
            for (CommonRepository repository : repositories)
            {
                if (hasMethod(method, repository.getClass()))
                {
                    return repository;
                }
            }
            return CommonRepository.EMPTY;
        }

        private boolean hasMethod(Method m, Class<?> repositoryType)
        {
            try
            {
                repositoryType.getDeclaredMethod(m.getName(), m.getParameterTypes());
                return true;
            }
            catch (NoSuchMethodException e)
            {
                //                e.printStackTrace();
            }

            Class<?> parentType = repositoryType.getSuperclass();
            if (parentType.equals(Object.class))
            {
                return false;
            }

            return hasMethod(m, parentType);
        }
    }
}
