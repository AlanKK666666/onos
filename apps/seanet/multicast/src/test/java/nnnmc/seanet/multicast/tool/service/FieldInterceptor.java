package nnnmc.seanet.multicast.tool.service;

import nnnmc.seanet.multicast.tool.service.annotation.InjectService;
import org.easymock.Mock;
import org.onosproject.cfg.impl.ConfigManager;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.Type;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class FieldInterceptor {
    protected static Map<Class<?>, Runnable> postProcessor = new ConcurrentHashMap<>();

    public static void init() {
        postProcessor.put(ConfigManager.class, new Runnable() {
            @Override
            public void run() {
                // TODO 修改FILE_PATH的路径
            }
        });
    }

    public static void initField(Object target) {
        Class<?> targetClass = target instanceof Class ? (Class<?>) target : target.getClass();
        Arrays.stream(targetClass.getDeclaredFields())
                .filter(field -> field.isAnnotationPresent(InjectService.class))
                .sorted(Comparator.comparing(field -> {
                    InjectService injectService = field.getAnnotation(InjectService.class);
                    return injectService.order();
                }))
                .forEach(field -> {
                    InjectService injectService = field.getAnnotation(InjectService.class);
                    Class<?> injectClass = injectService.implClazz();

                    boolean fieldStatic = Modifier.isStatic(field.getModifiers());
                    Object targetObj = fieldStatic ? targetClass : target;

                    Object currentValue = getFieldValue(target, field);
                    if (Objects.nonNull(currentValue)){
                        return;
                    }
                    Object service = ServiceUtil.getService(injectClass);
                    try {
                        field.setAccessible(true);
                        field.set(targetObj, service);
                    } catch (IllegalAccessException e) {
                    }
                });
    }

    public static void injectFieldFrom(Object target) {
        Map<Type, Object> mockFields = Arrays.stream(target.getClass().getDeclaredFields())
                .filter(field -> field.isAnnotationPresent(Mock.class))
                .filter(field -> {
                    Object currentValue = getFieldValue(target, field);
                    return Objects.nonNull(currentValue);
                })
                .collect(Collectors.toMap(Field::getGenericType, field -> getFieldValue(target, field)));

        ServiceUtil.getServiceMap().forEach((service, instance) -> {
            Arrays.stream(service.getDeclaredFields())
                    .filter(serviceField -> mockFields.containsKey(serviceField.getGenericType())).forEach(field -> {
                        boolean fieldStatic = Modifier.isStatic(field.getModifiers());
                        Object targetObj = fieldStatic ? service : instance;
                        try {
                            field.setAccessible(true);
                            field.set(targetObj, mockFields.get(field.getGenericType()));
                            System.out.println("field set value = " + field.getName() + " " + field.getGenericType());
                        } catch (IllegalAccessException e) {
                        }
                    });
        });
    }

    public static void injectFieldInto(Object target) {
        Class<?> targetClass = target instanceof Class ? (Class<?>) target : target.getClass();

        Arrays.stream(target.getClass().getDeclaredFields())
                .filter(field -> {
                    Object currentValue = getFieldValue(target, field);
                    return Objects.isNull(currentValue) && ServiceUtil.contains(field.getType());
                })
                .forEach(field -> {
                    boolean fieldStatic = Modifier.isStatic(field.getModifiers());
                    Object targetObj = fieldStatic ? targetClass : target;
                    try {
                        field.setAccessible(true);
                        field.set(targetObj, ServiceUtil.getService(field.getType()));
                    } catch (IllegalAccessException e) {
                        throw new RuntimeException(e);
                    }
                });
    }

    private static Object getFieldValue(Object target, Field field) {
        Class<?> targetClass = target instanceof Class ? (Class<?>) target : target.getClass();

        boolean fieldStatic = Modifier.isStatic(field.getModifiers());
        Object targetObj = fieldStatic ? targetClass : target;

        field.setAccessible(true);
        Object currentObj = null;
        try {
            currentObj = field.get(targetObj);
        } catch (IllegalAccessException e) {
        }
        return currentObj;
    }

}
