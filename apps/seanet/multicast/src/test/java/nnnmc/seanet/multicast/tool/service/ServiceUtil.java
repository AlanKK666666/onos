package nnnmc.seanet.multicast.tool.service;

import nnnmc.seanet.multicast.tool.BeanTools;
import nnnmc.seanet.multicast.tool.ComponentContextUtil;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Deactivate;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

public class ServiceUtil<T> {
    protected static Map<Class<?>, Object> serviceMap = Collections.synchronizedMap(new LinkedHashMap<>());
    protected static Map<Class<?>, AtomicBoolean> serviceStateMap = new ConcurrentHashMap<>();
    private static final AtomicBoolean DEFAULT_STATE = new AtomicBoolean(false);


    public static boolean contains(Class<?> clazz) {
        boolean containsKey = serviceMap.containsKey(clazz);
        if (!containsKey) {
            return serviceMap.keySet().stream()
                    .anyMatch(klass -> klass.isAssignableFrom(clazz) || clazz.isAssignableFrom(klass));
        }
        return true;
    }

    public static<T> T getService(Class<T> clazz) {
        return findService(getKey(clazz));
    }

    private static<T> Class<T> getKey(Class<T> clazz) {
        return (Class<T>) serviceMap.keySet().stream()
                .filter(klass -> klass.isAssignableFrom(clazz) || clazz.isAssignableFrom(klass))
                .findFirst().orElse(clazz);
    }

    private static <T> T findService(Class<T> clazz) {
        return (T) serviceMap.computeIfAbsent(clazz, key -> BeanTools.getInstance(key));
    }

    public static<T> void activateService(Class<T> clazz) {
        if (!serviceMap.containsKey(clazz) || serviceStateMap.getOrDefault(clazz, DEFAULT_STATE).get()) {
            return;
        }
        BeanTools.getMethodByAnnotation(clazz, Activate.class)
                .ifPresent(method -> {
                    boolean result = serviceStateMap.computeIfAbsent(clazz, key -> new AtomicBoolean(false))
                            .compareAndSet(false, true);
                    if (!result) {
                        return;
                    }
                    int parameterCount = method.getParameterCount();
                    if (parameterCount == 0) {
                        BeanTools.invokeMethod(findService(clazz), method);
                    } else {
                        BeanTools.invokeMethod(findService(clazz), method, ComponentContextUtil.getComponentContext(clazz));
                    }
                    System.out.printf("%s activate%n", clazz.getSimpleName());
                });
    }

    public static<T> void closeService(Class<T> clazz) {
        if (!serviceMap.containsKey(clazz) || !serviceStateMap.getOrDefault(clazz, DEFAULT_STATE).get()) {
            return;
        }
        BeanTools.getMethodByAnnotation(clazz, Deactivate.class)
                .ifPresent(method -> {
                    AtomicBoolean result = serviceStateMap.remove(clazz);
                    if (Objects.isNull(result) || !result.get()) {
                        return;
                    }
                    int parameterCount = method.getParameterCount();
                    if (parameterCount == 0) {
                        BeanTools.invokeMethod(findService(clazz), method);
                    } else {
                        BeanTools.invokeMethod(findService(clazz), method, ComponentContextUtil.getComponentContext(clazz));
                    }
                    System.out.printf("%s deactivate%n", clazz.getSimpleName());
                });
        serviceMap.remove(clazz);
    }

    public static Map<Class<?>, Object> getServiceMap() {
        return serviceMap;
    }

    public static void activateService() {
        serviceMap.keySet().forEach(ServiceUtil::activateService);
    }

    public static void deactivateService() {
        serviceMap.keySet().forEach(ServiceUtil::closeService);
    }
}
