package nnnmc.seanet.controller.multipath.util;

//import org.objectweb.asm.ClassReader;

import java.io.IOException;
import java.io.InputStream;
import java.lang.annotation.Annotation;
import java.lang.reflect.*;
import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public class BeanUtil {
    public static <T> T getInstance(Class<T> clazz) {
        try {
            Constructor<T> constructor = clazz.getDeclaredConstructor();
            return constructor.newInstance();
        } catch (NoSuchMethodException | InstantiationException | IllegalAccessException |
                InvocationTargetException e) {
        }
        return null;
    }

    public static Object invokeMethod(Object obj, String methodName, Object... args) {
        Class[] paramTypes = new Class[0];
        if (args != null && args.length > 0) {
            paramTypes = Arrays.stream(args).map(Object::getClass).toArray(Class[]::new);
        }
        try {
            Method method = obj.getClass().getDeclaredMethod(methodName, paramTypes);
            method.setAccessible(true);
            return method.invoke(obj, args);
        } catch (NoSuchMethodException | IllegalAccessException | InvocationTargetException e) {
        }
        return null;
    }

    public static Object invokeMethod(Object obj, Method method, Object... args) {
        try {
            method.setAccessible(true);
            return method.invoke(obj, args);
        } catch (IllegalAccessException | InvocationTargetException e) {
        }
        return null;
    }

    public static Object invokeMethod(Object obj, Predicate<Method> methodFilter, Object... args) {
        try {
            Object[] finalArgs = args;
            Optional<Method> methodOpt = Arrays.stream(obj.getClass().getDeclaredMethods())
                    .filter(methodFilter)
                    .filter(method -> {
                        int parameterCount = method.getParameterCount();
                        return finalArgs == null ? parameterCount == 0 : parameterCount == finalArgs.length;
                    }).findFirst();
            if (methodOpt.isPresent()) {
                Method method = methodOpt.get();
                method.setAccessible(true);

                int parameterCount = method.getParameterCount();
                if (parameterCount == 0) {
                    return method.invoke(obj);
                }
                return method.invoke(obj, args);
            }
        } catch (IllegalAccessException | InvocationTargetException e) {
        }
        return null;
    }

//    private static ClassReader getClassReader(Class<?> clazz) {
//        ClassLoader classLoader = Thread.currentThread().getContextClassLoader();
//        InputStream inputStream = classLoader.getResourceAsStream(clazz.getName().replace('.', '/') + ".class");
//        ClassReader classReader = null;
//        try {
//            classReader = new ClassReader(inputStream);
//        } catch (IOException e) {
//            throw new RuntimeException(e);
//        }
//        return classReader;
//    }

    public static Field getField(Class<?> clazz, String name) {
        Field field = null;
        try {
            field = clazz.getDeclaredField(name);
            field.setAccessible(true);
            return field;
        } catch (NoSuchFieldException e) {
            Class clazzSuper = clazz.getSuperclass();
            if (clazzSuper != Object.class) {
                return getField(clazzSuper, name);
            }
        }
        return field;
    }

    public static void setValue(Object obj, String fieldName, Object value) {
        Class<?> clazz = null;
        if (obj instanceof Class) {
            clazz = (Class<?>) obj;
        } else {
            clazz = obj.getClass();
        }
        Field field = getField(clazz, fieldName);
        if (Modifier.isFinal(field.getModifiers())) {
            removeFinalModifier(field);
            if (value instanceof Map) {
                Map map = (Map) getValue(obj, fieldName, value.getClass());
                map.clear();
                map.putAll((Map)value);
                return;
            }
        }

        try {
            field.set(obj, value);
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }

    public static <T> T getValue(Object obj, String fieldName, Class<T> valueType) {
        Class<?> clazz = null;
        if (obj instanceof Class) {
            clazz = (Class<?>) obj;
        } else {
            clazz = obj.getClass();
        }
        Field field = getField(clazz, fieldName);

        try {
            if (Objects.isNull(field)) {
                Constructor<T> constructor = valueType.getDeclaredConstructor();
                constructor.setAccessible(true);
                return constructor.newInstance();
            }
            Object value = field.get(obj);
            return (T) value;
        } catch (IllegalAccessException | InvocationTargetException | InstantiationException | NoSuchMethodException e) {
            throw new RuntimeException(e);
        }
    }

    public static Field getModifiersField() {
        // return Field.class.getDeclaredField("modifiers");
        Method getDeclaredFields0 = null;
        try {
            getDeclaredFields0 = Class.class.getDeclaredMethod("getDeclaredFields0", boolean.class);
            getDeclaredFields0.setAccessible(true);
            Field[] fields = (Field[]) getDeclaredFields0.invoke(Field.class, false);
            return Arrays.stream(fields).filter(field -> "modifiers".equals(field.getName())).findFirst().orElse(null);
        } catch (NoSuchMethodException | IllegalAccessException | InvocationTargetException e) {
            throw new RuntimeException(e);
        }
    }

    public static void removeFinalModifier(Field field) {
        Field modifiersField = getModifiersField();
        modifiersField.setAccessible(true);
        try {
            modifiersField.setInt(field, field.getModifiers() & ~Modifier.FINAL);
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }

    public static void injectMockedObject(Object sourceObj, Class<? extends Annotation> annotationClass, Object targetObj) {
        Field[] sourceFields = sourceObj.getClass().getDeclaredFields();
        if (sourceFields == null || sourceFields.length == 0) {
            return;
        }
        Map<Type, List<Field>> filedTypeMap = Arrays.stream(sourceFields)
                .filter(field -> field.isAnnotationPresent(annotationClass))
                .collect(Collectors.groupingBy(Field::getGenericType));

        Field[] targetFields = targetObj.getClass().getDeclaredFields();
        if (targetFields == null || targetFields.length == 0) {
            return;
        }
    }

}
