package nnnmc.seanet.controller.iproute.service.impl;

import nnnmc.seanet.controller.iproute.bean.AppAlarmType;
import nnnmc.seanet.controller.iproute.bean.GatewayProbe;
import nnnmc.seanet.controller.iproute.dao.GatewayProbeDao;
import nnnmc.seanet.controller.iproute.service.SystemService;
import org.onlab.packet.IpAddress;
import org.onosproject.alarm.AlarmInfo;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.net.DeviceId;
import org.onosproject.net.Host;
import org.onosproject.net.host.HostProvider;
import org.onosproject.net.host.HostProviderRegistry;
import org.onosproject.net.host.HostProviderService;
import org.onosproject.net.provider.AbstractProvider;
import org.onosproject.net.provider.ProviderId;
import org.onosproject.task.ScheduleTask;
import org.onosproject.task.TaskExecuteService;
import org.onosproject.task.TaskPriority;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.TimeUnit;

/**
 * @author puhaiyang
 * @since 2023/11/23 10:35
 * SystemServiceImpl,include Northbound Service,SouthBound Service and other platform service
 */
@Component(immediate = true, service = SystemService.class)
public class SystemServiceImpl implements SystemService {
    private final Logger log = LoggerFactory.getLogger(getClass());

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ApplicationAlarmService alarmService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected TaskExecuteService taskExecuteService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected GatewayProbeDao gatewayProbeDao;
    // for hostProviderService,begin
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected HostProvider hostLocationProvider;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected HostProviderRegistry hostProviderRegistry;
    protected HostProviderService hostProviderService;
    private final HostProvider hostProvider = new InternalHostProvider();
    private static final ProviderId PID = new ProviderId("of", "org.onosproject.provider.host", true);
    // for hostProviderService,end

    @Activate
    public void activate(ComponentContext context) {
        // 引用hostLocationProvider，使hostProvider已被就绪
        log.info("register hostProviderService,id={}", hostLocationProvider.id());
        hostProviderService = hostProviderRegistry.register(hostProvider);
        log.info("registerHostProvider success");
    }

    @Deactivate
    public void deactivate(ComponentContext context) {
        hostProviderRegistry.unregister(hostProvider);
        hostProviderService = null;
    }

    @Override
    public void execute(Runnable task, TaskPriority priority) {
        taskExecuteService.execute(task, priority);
    }

    @Override
    public ScheduleTask schedule(Runnable task) {
        return taskExecuteService.schedule(task);
    }

    @Override
    public ScheduleTask schedule(Runnable task, int delay, TimeUnit timeUnit) {
        return taskExecuteService.schedule(task, delay, timeUnit);
    }

    @Override
    public ScheduleTask scheduleAtFixedRate(Runnable task, long initialDelay, long period, TimeUnit unit) {
        return taskExecuteService.scheduleAtFixedRate(task, initialDelay, period, unit);
    }

    @Override
    public HostProviderService getHostProviderService() {
        return hostProviderService;
    }

    @Override
    public void sendAlarm(AppAlarmType appAlarmType, String alarmContent) {
        //build a alarmInfo;see https://seanetnetworktech.feishu.cn/wiki/UUouwsrWyix4NwkJolNcKlPXn2c
        AlarmInfo alarmInfo = new AlarmInfo(appAlarmType, appAlarmType.getAlarmLevel(), alarmContent);
        //call send method
        if (!alarmService.sendAlarm(alarmInfo)) {
            log.info("send alarm fail,title={},content={}", appAlarmType.getAlarmTitle(), alarmContent);
        } else {
            log.info("send alarm success,title={},content={}", appAlarmType.getAlarmTitle(), alarmContent);
        }
    }

    @Override
    public void updateGatewayState(DeviceId deviceId, IpAddress ipAddress, Integer state) {
        //TODO batch operation
        GatewayProbe gatewayProbe = gatewayProbeDao.get(deviceId, ipAddress);
        if (gatewayProbe != null) {
            gatewayProbe.setState(state);
            gatewayProbeDao.update(gatewayProbe);
        }
    }

    /**
     * InternalHostProvider,for get HostProviderService
     */
    private class InternalHostProvider extends AbstractProvider implements HostProvider {

        /**
         * Creates a provider with the supplier identifier.
         */
        protected InternalHostProvider() {
            super(PID);
        }

        @Override
        public void triggerProbe(Host host) {
            // nothing to do
        }
    }
}
