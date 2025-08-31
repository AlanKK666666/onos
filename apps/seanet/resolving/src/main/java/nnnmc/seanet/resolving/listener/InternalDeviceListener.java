package nnnmc.seanet.resolving.listener;

import nnnmc.seanet.controller.util.CheckDevice;
import nnnmc.seanet.resolving.bean.ResolvingLogoff;
import nnnmc.seanet.resolving.dao.DeviceInterfDAO;
import nnnmc.seanet.resolving.service.AvailableDeviceService;
import nnnmc.seanet.resolving.service.PacketSendService;
import nnnmc.seanet.resolving.util.AppConfig;
import nnnmc.seanet.resolving.util.RequestUtil;
import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceEvent;
import org.onosproject.net.device.DeviceListener;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.host.HostService;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ExecutorService;

/**
 * @author puhaiyang
 * @since 2022/12/1 22:04
 * InternalDeviceListener
 */
public class InternalDeviceListener implements DeviceListener {
    private final Logger log = LoggerFactory.getLogger(getClass());
    private final ExecutorService executor;
    /**
     * 设备接口
     */
    private final DeviceService deviceService;

    private final InterfaceService interfaceService;

    /**
     * 数据包发送服务
     */
    private final PacketSendService packetSendService;


    private final AvailableDeviceService availableDeviceService;

    public InternalDeviceListener(ExecutorService executorService,
                                  DeviceService deviceService,
                                  InterfaceService interfaceService,
                                  PacketSendService packetSendService,
                                  AvailableDeviceService availableDeviceService) {
        this.executor = executorService;
        this.deviceService = deviceService;
        this.interfaceService = interfaceService;
        this.packetSendService = packetSendService;
        this.availableDeviceService = availableDeviceService;
    }

    @Override
    public void event(DeviceEvent event) {
        if (event.type() == DeviceEvent.Type.DEVICE_AVAILABILITY_CHANGED) {
            executor.execute(() -> {
                processDeviceStateChangedEvent(event);
            });
        }
    }

    /**
     * 设备状态改变事件
     */
    private void processDeviceStateChangedEvent(DeviceEvent event) {
        DeviceId deviceId = event.subject().id();
        if (!deviceService.isAvailable(deviceId)) {
            log.info("device status change to:unavailable, deviceId={}", deviceId);
            processDeviceDown(deviceId);
        }

    }

    /**
     * <p>
     * 处理设备下线事件
     *
     * 收到设备下线事件后，需要将该设备之前在解析系统注册的信息进行注销
     * 1、获取该设备的所有接口，并将每一个接口都向解析系统发起注销
     * 2、由于当前设备已下线，所以需要通过其他设备向解析系统注销，需要另外获取一台可用设备
     * </p>
     *
     * @param deviceId  设备ID
     */
    private void processDeviceDown(DeviceId deviceId) {
        Set<Interface> infs = Optional.ofNullable(interfaceService.getInterfacesByDeviceId(deviceId)).orElse(new HashSet<>());
        DeviceId availableDevId = availableDeviceService.getAvailableDeviceHasInfs();
        if (!infs.isEmpty() && Objects.nonNull(availableDevId)) {
            log.info("process device:{} down event, available deviceId={}", deviceId, availableDevId);
            // 离线设备的每个接口都需要发起注销的packet_out，因为中心控制器感知不到注册时用的是哪个接口
            if (CheckDevice.checkP4(deviceId)) {
                processP4DeviceDown(availableDevId, deviceId);
            } else if (CheckDevice.checkPof(deviceId)) {
                processPOFDeviceDown(availableDevId, infs);
            }
        } else {
            log.warn("There is no other available device, or down device:{} interfaces is empty.", deviceId);
        }
    }

    /**
     * 处理P4设备下线，由于P4设备属于中心控制器在管理注册，所以知道它注册的接口地址，无需每个接口IP地址逐一进行注销
     *
     * @param availableDevId        可用设备ID
     * @param downDevId             下线的设备ID
     */
    private void processP4DeviceDown(DeviceId availableDevId, DeviceId downDevId) {
        Interface availableInf = DeviceInterfDAO.getDeviceInterf(availableDevId);
        IpAddress downDevInfIp = DeviceInterfDAO.getDeviceIpaddr(downDevId);
        log.info("process p4 device down, send packet out. availableInf={}, dowDevInfIp:{}", availableInf, downDevInfIp);
        if (Objects.nonNull(availableInf) && Objects.nonNull(downDevInfIp)) {
            ResolvingLogoff resolvingLogoff = new ResolvingLogoff();
            resolvingLogoff.setRequestId(RequestUtil.genRequestId());
            resolvingLogoff.setEidCidNa(AppConfig.genEidCidNa(downDevInfIp));      //使用downInf获取eid+cid+na标识符号进行注销操作
            resolvingLogoff.setTimestamp(RequestUtil.timestampSecods());
            //下发packet out
            packetSendService.doUdpPacketOut(availableDevId, availableInf, resolvingLogoff);
            //解绑
            DeviceInterfDAO.unbindDeviceInterf(downDevId);
        }
    }

    /**
     * 处理POF设备下线
     *
     * 由于POF设备下发注册的packet_out是由本地控制器下发，中心控制器不知道注册用的哪个接口地址
     * 所以需要每个接口地址逐一进行注销
     *
     * @param availableDevId       可用设备ID
     * @param downDevInfs           下线设备的所有接口
     */
    private void processPOFDeviceDown(DeviceId availableDevId, Set<Interface> downDevInfs) {
        //可用设备连接到解析服务器的出接口
        Interface egressInf = availableDeviceService.getAvailableDeviceEgressInf(availableDevId, AppConfig.resolvingServerIp);
        //下线设备的每一个接口，都需要执行一次注销操作
        try {

            log.info("resolving interface infs={}", downDevInfs);
            downDevInfs.stream().forEach(downInf -> {
                List<InterfaceIpAddress> ipList = downInf.ipAddressesList();
                log.info("resolving down device interface ipList : {}", ipList);
                if (Objects.nonNull(ipList) && (!ipList.isEmpty())) {
                    for (InterfaceIpAddress ipAddress : ipList) {
                        //下线设备的接口下每一个地址，都发一次注销操作
                        if (ipAddress.ipAddress().isIp6()) {
                            log.info("resolving send unregister packetout,deviceId={}, egressInf={},ipaddress={}",
                                    availableDevId, egressInf, ipAddress);
                            ResolvingLogoff resolvingLogoff = new ResolvingLogoff();
                            resolvingLogoff.setRequestId(RequestUtil.genRequestId());
                            resolvingLogoff.setEidCidNa(AppConfig.genEidCidNa(ipAddress.ipAddress()));
                            resolvingLogoff.setTimestamp(RequestUtil.timestampSecods());
                            packetSendService.doUdpPacketOut(availableDevId, egressInf, resolvingLogoff);
                        }
                    }
                }
            });
        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }
    }

}
