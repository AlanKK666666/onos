package nnnmc.seanet.multicast.tool.service;

import nnnmc.seanet.multicast.tool.BeanTools;
import nnnmc.seanet.multicast.tool.ComponentContextUtil;
import org.onosproject.cfg.ConfigService;
import org.onosproject.cfg.impl.ConfigManager;
import org.onosproject.task.impl.TaskExecuteManager;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Deactivate;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

public class ConfigServiceUtil {
    private static volatile ConfigService configService;
    private static final AtomicBoolean ACTIVATED = new AtomicBoolean(false);

    public static ConfigService getConfigService() {
        if(configService == null) {
            synchronized (ConfigServiceUtil.class) {
                if (configService == null) {
                    configService = new ConfigManager();
                }
            }
        }
        return configService;
    }

    public static void activateConfigService() {
        if (Objects.isNull(configService) || ACTIVATED.get()) {
            return;
        }
        BeanTools.getMethodByAnnotation(ConfigManager.class, Activate.class)
                .ifPresent(method -> {
                    int parameterCount = method.getParameterCount();
                    BeanTools.invokeMethod(configService, method, parameterCount == 0 ? new Object[0]
                            : ComponentContextUtil.getComponentContext(TaskExecuteManager.class));
                    System.out.println("ConfigManager activate");
                    ACTIVATED.set(true);
                });
    }

    public static void closeConfigService() {
        if (Objects.isNull(configService) || !ACTIVATED.get()) {
            return;
        }
        BeanTools.getMethodByAnnotation(TaskExecuteManager.class, Deactivate.class)
                .ifPresent(method -> {
                    int parameterCount = method.getParameterCount();
                    BeanTools.invokeMethod(configService, method, parameterCount == 0 ? new Object[0]
                            : ComponentContextUtil.getComponentContext(TaskExecuteManager.class));
                    System.out.println("TaskExecuteManager activate");
                    ACTIVATED.set(false);
                });
        configService = null;
    }
}
