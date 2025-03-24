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
        List<CommonRepository> repositories = buildCommonRepository(interfaceType, entityMeta, invoker);
        if (repositories.isEmpty())
        {
            throw new RuntimeException("build common repository failed, interface type is " + interfaceType);
        }

        Map<Method, CommonRepository> repositoryMap = INTERFACE_TO_REPOSITORY_MAP.computeIfAbsent(interfaceType, k -> new ConcurrentHashMap<>());
        @SuppressWarnings("unchecked") Repository<K, T> repository = (Repository<K, T>)Proxy.newProxyInstance(getClassLoader(), new Class[] {interfaceType},
                new InvocationHandler()
                {
                    @SuppressWarnings("unchecked")
                    @Override
                    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable
                    {
                        String methodName = method.getName();
                        for (CommonRepository repository : repositories)
                        {
                            if (ObjectUtils.nullSafeEquals(SAVE_NAME, methodName) && isArgsCount(args, 2))
                            {
                                if (args[1] instanceof PartialUpdate)
                                {
                                    repository.save(args[0], (PartialUpdate<Object>)args[1]);
                                    return null;
                                }
                                repository.save(args[0], args[1]);
                                return null;
                            }

                            if (ObjectUtils.nullSafeEquals(GET_NAME, methodName) && isArgsCount(args, 1))
                            {
                                return repository.get(args[0]);
                            }

                            if (ObjectUtils.nullSafeEquals(DELETE_NAME, methodName) && isArgsCount(args, 1))
                            {
                                repository.delete(args[0]);
                                return null;
                            }

                            if (ObjectUtils.nullSafeEquals(COUNT_NAME, methodName) && isArgsCount(args, 0))
                            {
                                return repository.count();
                            }

                            if (ObjectUtils.nullSafeEquals(LIST_NAME, methodName) && isArgsCount(args, 0))
                            {
                                return repository.list();
                            }
                        }

                        CommonRepository targetRepository = repositoryMap.computeIfAbsent(method, m -> {
                            for (CommonRepository repository : repositories)
                            {
                                try
                                {
                                    Class<?> repositoryType = repository.getClass();
                                    repositoryType.getDeclaredMethod(m.getName(), m.getParameterTypes());
                                    return repository;
                                }
                                catch (NoSuchMethodException ignored)
                                {

                                }
                            }

                            if (ObjectUtils.nullSafeEquals(EQUALS, methodName) && isArgsCount(args, 1))
                            {
                                return repositories.get(0);
                            }

                            if (ObjectUtils.nullSafeEquals(HASH_CODE, methodName) && isArgsCount(args, 0))
                            {
                                return repositories.get(0);
                            }

                            if (ObjectUtils.nullSafeEquals(TO_STRING, methodName) && isArgsCount(args, 0))
                            {
                                return repositories.get(0);
                            }

                            return CommonRepository.EMPTY;
                        });

                        if (targetRepository == CommonRepository.EMPTY)
                        {
                            throw new NoSuchMethodException("method:" + method.getName());
                        }

                        return method.invoke(targetRepository, args);
                    }
                });
        return repository;
    }

    private static final Map<Class<?>, Map<Method, CommonRepository>> INTERFACE_TO_REPOSITORY_MAP = new ConcurrentHashMap<>();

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
}
