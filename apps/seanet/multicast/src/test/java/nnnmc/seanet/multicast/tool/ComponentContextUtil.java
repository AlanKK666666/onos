package nnnmc.seanet.multicast.tool;

import com.google.common.collect.ImmutableSet;
import org.onosproject.cfg.ConfigProperty;
import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceReference;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.ComponentInstance;
import org.osgi.service.component.annotations.Component;

import java.util.Dictionary;
import java.util.Hashtable;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class ComponentContextUtil {
    public static ComponentContext getComponentContext(Class<?> clazz) {
        return new ComponentContext() {
            @Override
            public Dictionary<String, Object> getProperties() {
                return getDictionary(clazz);
            }

            @Override
            public Object locateService(String name) {
                return null;
            }

            @Override
            public <S> S locateService(String name, ServiceReference<S> reference) {
                return null;
            }

            @Override
            public Object[] locateServices(String name) {
                return new Object[0];
            }

            @Override
            public BundleContext getBundleContext() {
                return null;
            }

            @Override
            public Bundle getUsingBundle() {
                return null;
            }

            @Override
            public ComponentInstance getComponentInstance() {
                return null;
            }

            @Override
            public void enableComponent(String name) {

            }

            @Override
            public void disableComponent(String name) {

            }

            @Override
            public ServiceReference<?> getServiceReference() {
                return null;
            }
        };
    }

    private static Dictionary<String, Object> getDictionary(Class<?> clazz) {
        Set<ConfigProperty> properties =  getProperties(clazz);
        Map<String, Object> hashmap = properties.stream()
                .collect(Collectors.toMap(ConfigProperty::name, ConfigProperty::value));
        return new Hashtable<>(hashmap);
    }

    public static Set<ConfigProperty> getProperties(Class<?> clazz) {
        ImmutableSet.Builder<ConfigProperty> builder = ImmutableSet.builder();
        List<String> property = BeanTools.getAnnotationValue(clazz, Component.class, "property");
        for (String propertyEle : property) {
            builder.add(getConfigProperty(propertyEle));
        }
        return builder.build();
    }

    public static ConfigProperty getConfigProperty(String propertyEle) {
        String[] config = propertyEle.split("[:=]");
        return ConfigProperty.defineProperty(config[0], ConfigProperty.Type.valueOf(config[1].toUpperCase()), config[2], config[0]);
    }
}
