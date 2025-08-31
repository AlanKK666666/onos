package nnnmc.seanet.overlay.linkmonitor;

import nnnmc.seanet.overlay.AppAlarmType;
import nnnmc.seanet.overlay.entity.*;
import nnnmc.seanet.overlay.service.OverlayMongoService;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.packet.PacketService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.onosproject.task.TaskExecuteService;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.alarm.AlarmInfo;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.packet.PacketProcessor;

import java.util.List;
import java.util.Set;
import java.util.TimerTask;
import java.util.concurrent.TimeUnit;

/**
 * 周期执行链路监测任务
 *
 * @author xiewei
 * @date 2023/11/25
 * @since SeaCentralCtl 1.4.0
 **/
public class LinkMonitor {
    private static final Logger log = LoggerFactory.getLogger(LinkMonitor.class);
    public static final int CHECK_INTERVAL = 30*60*1000;
    public static final int TIMEOUT = CHECK_INTERVAL*2;
    public static final int INITIAL_DELAY = 0;//开始周期检查任务前的延迟时间
    protected static TaskExecuteService taskExecuteService;
    protected static ApplicationAlarmService alarmService;
    protected static OverlayMongoService overlayMongoService;

    protected static PacketService packetService;
    protected static InterfaceService interfaceService;
    protected static DeviceService deviceService;
    protected static MastershipService mastershipService;
    protected static Prober prober;

    private TimerTask monitoringTimer = null;

    public LinkMonitor(TaskExecuteService taskExecuteService,
                       ApplicationAlarmService alarmService,
                       OverlayMongoService overlayMongoService,
                       PacketService packetService,
                       InterfaceService interfaceService,
                       DeviceService deviceService,
                       MastershipService mastershipService){
        LinkMonitor.taskExecuteService = taskExecuteService;
        LinkMonitor.alarmService = alarmService;
        LinkMonitor.packetService = packetService;
        LinkMonitor.overlayMongoService = overlayMongoService;
        LinkMonitor.interfaceService = interfaceService;
        LinkMonitor.deviceService = deviceService;
        LinkMonitor.prober = new Prober(packetService, interfaceService, deviceService);
        LinkMonitor.mastershipService = mastershipService;
    }

    public void start() {
        if(monitoringTimer != null){
            log.error("monitor already started!");
            return;
        }
        packetService.addProcessor(prober, PacketProcessor.director(120));
        taskExecuteService.schedule(this::initialChecking);
        monitoringTimer = taskExecuteService.scheduleAtFixedRate(()->checkLinks(),CHECK_INTERVAL,CHECK_INTERVAL,TimeUnit.MILLISECONDS);
    }

    public void stop() {
        monitoringTimer.cancel();
        packetService.removeProcessor(prober);
        monitoringTimer = null;
    }

    private void checkLinks(){
        Set<OverlayLink> linkList = overlayMongoService.getOverlayLink();
        for (OverlayLink link : linkList){
            //每条link只由deviceid1发出探测包
            if(mastershipService.isLocalMaster(link.getDeviceId1())){
                if(System.currentTimeMillis() - link.getTimeStamp() > TIMEOUT){
                    sendAlarm(link);
                }
                prober.sendProb(link);
            }
        }
    }
    private void initialChecking(){
        Set<OverlayLink> linkList = overlayMongoService.getOverlayLink();
        for (OverlayLink link : linkList){
            prober.sendProb(link);
        }
    }

    /**
     * 向网管发送链路失效警告
     *
     * @param link 失效链路
     */
    public static void sendAlarm(OverlayLink link){
         String content = "overlay Link failed! Link: "+ link.toString();
         AlarmInfo alarmInfo = new AlarmInfo(AppAlarmType.OVERLAY_NEXTHOP_UNREACHABLE,AppAlarmType.OVERLAY_NEXTHOP_UNREACHABLE.getAlarmLevel(),content);
         alarmService.sendAlarm(alarmInfo);
         log.warn(content);
    }
}
