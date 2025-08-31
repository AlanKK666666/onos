package nnnmc.seanet.controller.iproute.task;

import nnnmc.seanet.common.util.DeviceUtil;
import nnnmc.seanet.controller.iproute.bean.SystemEnv;
import nnnmc.seanet.controller.iproute.dao.DeviceRibDao;
import nnnmc.seanet.controller.iproute.dao.SystemEnvDao;
import nnnmc.seanet.controller.iproute.service.MonitorService;
import nnnmc.seanet.controller.iproute.service.PacketSendService;
import nnnmc.seanet.controller.iproute.service.SystemService;
import nnnmc.seanet.controller.iproute.util.ConfigUtil;
import org.apache.commons.collections.CollectionUtils;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.onlab.packet.IpAddress;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.Host;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.host.HostAdminService;
import org.onosproject.task.ScheduleTask;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

/**
 * @author puhaiyang
 * @since 2023/11/11 16:52
 * TaskManager
 */
@Component(immediate = true)
@Service
public class TaskManager {
    private final Logger log = LoggerFactory.getLogger(getClass());

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceService deviceService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceRibDao deviceRibDAO;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected SystemEnvDao systemEnvDao;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected SystemService systemService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected PacketSendService packetSendService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected MonitorService monitorService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected HostAdminService hostAdminService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected MastershipService mastershipService;

    private ScheduleTask gatewayMonitorTask;
    private ScheduleTask envMonitorTask;

    /**
     * 定时任务执行锁，确保同一个任务某一时刻只有一个在执行；当前系统为未指定Misfire策略，使用的是MISFIRE_INSTRUCTION_SMART_POLICY对应永久定时任务则为MISFIRE_INSTRUCTION_FIRE_NOW（立即执行）
     */
    private final Lock lock = new ReentrantLock(false);
    private final AtomicInteger queryWheelFlag = new AtomicInteger(0);

    @Activate
    public void activate(ComponentContext context) {
        log.info("TaskManager activate");
        gatewayMonitorTask = systemService.scheduleAtFixedRate(this::gatewayTimerCheck, ConfigUtil.gwProbeRate, ConfigUtil.gwProbeRate, TimeUnit.MILLISECONDS);
        envMonitorTask = systemService.scheduleAtFixedRate(this::envTimerCheck, 1, 1, TimeUnit.MINUTES);
    }

    private void envTimerCheck() {
        List<SystemEnv> systemEnvs = systemEnvDao.listByType(0);
        for (SystemEnv systemEnv : systemEnvs) {
            if (systemEnv.getDeviceId() == null || systemEnv.getHostIpAddr() == null) {
                log.warn("did or hostIp is null,info={}", systemEnv);
                continue;
            }
            //进行探测
            monitorService.systemEnvReachableProbe(systemEnv.getDeviceId(), systemEnv.getHostIpAddr());
        }
    }

    protected void gatewayTimerCheck() {
        log.debug("gatewayTimerCheck prepare start,thread={}", Thread.currentThread());
        if (lock.tryLock()) {
            try {
                log.debug("gatewayTimerCheck start,thread={}", Thread.currentThread());
                boolean hostProbeRunFlag = hostProbeShouldBeRun();
                deviceService.getDevices().forEach(device -> {
                    DeviceId deviceId = device.id();
                    if (!DeviceUtil.isPof(deviceId)) {
                        log.debug("skip not pof device,deviceId={}", deviceId);
                        return;
                    }
                    if (!mastershipService.isLocalMaster(deviceId)) {
                        log.debug("skip not master device,deviceId={}", deviceId);
                        return;
                    }
                    //直接查询网关ip
                    Set<IpAddress> gatewayList = deviceRibDAO.getGatewayList(device.id());
                    Set<IpAddress> hostIps = new HashSet<>();
                    if (hostProbeRunFlag) {
                        hostIps.addAll(getProbeHostIps(device));
                    }
                    monitorService.gatewayReachableProbe(device.id(), gatewayList, hostIps);
                });
                log.debug("gatewayTimerCheck end,thread={}", Thread.currentThread());
            } finally {
                lock.unlock();
            }
        } else {
            log.debug("gatewayTimerCheck start failed,cant get the lock, thread={}", Thread.currentThread());
        }
    }

    private boolean hostProbeShouldBeRun() {
        if (queryWheelFlag.incrementAndGet() >= ConfigUtil.hostProbeRatio) {
            log.debug("probeHost should be fired");
            queryWheelFlag.set(0);
            // host本次将启动host探测
            return true;
        }
        return false;
    }

    private Set<IpAddress> getProbeHostIps(Device device) {
        Set<IpAddress> hostIps = new HashSet<>();
        log.debug("probeHost fired");
        // host本次将启动host探测
        Set<Host> hosts = hostAdminService.getConnectedHosts(device.id());
        for (Host host : hosts) {
            if (CollectionUtils.isEmpty(host.ipAddresses())) {
                //host的ip为空了，则删除此host
                log.info("host`s ip is empty,remove host={}", host);
                hostAdminService.removeHost(host.id());
            } else {
                hostIps.addAll(host.ipAddresses());
            }
        }
        return hostIps;
    }

    @Deactivate
    public void deactivate(ComponentContext context) {
        gatewayMonitorTask.cancel();
        envMonitorTask.cancel();
    }
}
