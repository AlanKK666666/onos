package nnnmc.seanet.overlay;

import nnnmc.seanet.overlay.entity.OverlayIp;
import nnnmc.seanet.overlay.flowrulesender.OverlayRuleSender;
import org.onlab.packet.Ip6Address;
import org.onosproject.core.ApplicationId;
import org.onosproject.net.Device;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleEvent;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.*;
import org.onosproject.cluster.NodeId;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.DeviceId;
import nnnmc.seanet.common.util.DeviceUtil;

import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.onosproject.task.TaskExecuteService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
/**
 * <pre>
 *
 * <pre/>
 *
 * @author xiewei
 * @date 2023/12/14
 * @since SeaCentralCtl 1.4.0
 **/
public class OverlayInterfaceListener implements InterfaceListener {
    private static final Logger log = LoggerFactory.getLogger(OverlayInterfaceListener.class);

    private OverlayRuleSender ruleSender;
    private InterfaceService interfaceService;
    private DeviceService deviceService;
    private ApplicationId appId;
    private TaskExecuteService taskExecuteService;
    private MastershipService mastershipService;
    public OverlayInterfaceListener(OverlayRuleSender flowRuleSender, InterfaceService interfaceService, DeviceService deviceService, ApplicationId appId, TaskExecuteService taskExecuteService, MastershipService mastershipService){
        this.ruleSender = flowRuleSender;
        this.interfaceService = interfaceService;
        this.deviceService = deviceService;
        this.appId = appId;
        this.taskExecuteService = taskExecuteService;
        this.mastershipService = mastershipService;
    }

    @Override
    public void event(InterfaceEvent event) {
        taskExecuteService.schedule(()->processInterfaceEvent(event));
    }

    private void processInterfaceEvent(InterfaceEvent event) {
        DeviceId deviceId = event.subject().connectPoint().deviceId();
        Device device = deviceService.getDevice(deviceId);
        if(!DeviceUtil.isPof(deviceId)){
            log.info("intf event but not pof. deviceId={}, event.type()={}.",deviceId,event.type());
            return;
        }
        if(!mastershipService.isLocalMaster(deviceId)){
            log.info("intf event but not master. deviceId={}, event.type()={}.",deviceId,event.type());
            return;
        }
        log.info("init deviceId={}, event.type()={}.",deviceId,event.type());
        switch (event.type()) {
            case INTERFACE_ADDED:
            {
                Interface intf = event.subject();
                intf.ipAddressesList().stream().forEach(interfaceIpAddress -> {if(interfaceIpAddress.ipAddress().isIp6()){
                                                                                ruleSender.addLocalIpEntry(deviceId,interfaceIpAddress.ipAddress().getIp6Address());}
                                                                            });
                if(DeviceUtil.isLittleNode(deviceService.getDevice(deviceId))){
                    InterfaceIpAddress intfIp = intf.ipAddressesList().stream().findFirst().orElse(null);
                    if(intfIp != null && intfIp.ipAddress().isIp6()){
                        ruleSender.updateRoute(deviceId,new OverlayIp(deviceId.toString()),null,intfIp.ipAddress().getIp6Address(),true);
                    }
                }else if(DeviceUtil.isBigNode(deviceService.getDevice(deviceId))){
                    InterfaceIpAddress intfIp = intf.ipAddressesList().stream().findFirst().orElse(null);
                    if(intfIp != null && intfIp.ipAddress().isIp6()){
                        ruleSender.updateRoute(deviceId,new OverlayIp(intfIp.ipAddress().getIp6Address().toString()),null,intfIp.ipAddress().getIp6Address(),false);
                    }
                }
            }
            break;
            case INTERFACE_UPDATED://删除旧的interface ip，添加新的
            {
                Interface intf_new = event.subject();
                Interface intf_old = event.prevSubject();

                intf_old.ipAddressesList().stream().forEach(interfaceIpAddress -> {if(interfaceIpAddress.ipAddress().isIp6()){
                    ruleSender.delLocalIpEntry(deviceId,interfaceIpAddress.ipAddress().getIp6Address());}
                });
                intf_new.ipAddressesList().stream().forEach(interfaceIpAddress -> {if(interfaceIpAddress.ipAddress().isIp6()){
                    ruleSender.addLocalIpEntry(deviceId,interfaceIpAddress.ipAddress().getIp6Address());}
                });

                if(DeviceUtil.isLittleNode(deviceService.getDevice(deviceId))){
                    InterfaceIpAddress intfIpOld = intf_old.ipAddressesList().stream().findFirst().orElse(null);
                    InterfaceIpAddress intfIpNew = intf_new.ipAddressesList().stream().findFirst().orElse(null);
                    Ip6Address oldIntfV6Ip = null;
                    Ip6Address newIntfV6Ip = null;
                    
                    if(intfIpOld != null && intfIpOld.ipAddress().isIp6()){
                        oldIntfV6Ip = intfIpOld.ipAddress().getIp6Address();
                    }
                    
                    if(intfIpNew != null && intfIpNew.ipAddress().isIp6()){
                        newIntfV6Ip = intfIpNew.ipAddress().getIp6Address();
                    }
                    ruleSender.updateRoute(deviceId,new OverlayIp(deviceId.toString()),oldIntfV6Ip, newIntfV6Ip,true);
                }else if(DeviceUtil.isBigNode(deviceService.getDevice(deviceId))){//下发配置中需要新ip才能下发的表项，不删除旧ip相关表项，旧ip表项在删除配置时删除
                    InterfaceIpAddress intfIpNew = intf_new.ipAddressesList().stream().findFirst().orElse(null);
                    Ip6Address newIntfV6Ip = null;
                    if(intfIpNew != null && intfIpNew.ipAddress().isIp6()){
                        newIntfV6Ip = intfIpNew.ipAddress().getIp6Address();
                    }
                    if(newIntfV6Ip != null){
                        ruleSender.updateRoute(deviceId,new OverlayIp(newIntfV6Ip.toString()),null, newIntfV6Ip,false);
                    }
                }
            }
            break;
            case INTERFACE_REMOVED:
            {
                Interface intf = event.subject();
                intf.ipAddressesList().stream().forEach(interfaceIpAddress -> {
                    if(interfaceIpAddress.ipAddress().isIp6()){//判断相同device上是否还有相同ip
                        if(interfaceService.getInterfacesByIp(interfaceIpAddress.ipAddress()).stream().noneMatch(curintf -> curintf.connectPoint().deviceId().equals(intf.connectPoint().deviceId()))){
                            ruleSender.delLocalIpEntry(deviceId,interfaceIpAddress.ipAddress().getIp6Address());
                        }
                    }
                });
                /**
                 * device不存在时，以ipv6Id配置的路由也不会下发
                 */
                if(DeviceUtil.isLittleNode(deviceService.getDevice(deviceId))){
                    InterfaceIpAddress intfIp = intf.ipAddressesList().stream().findFirst().orElse(null);
                    if(intfIp != null && intfIp.ipAddress().isIp6()){
                        ruleSender.updateRoute(deviceId,new OverlayIp(deviceId.toString()),intfIp.ipAddress().getIp6Address(), null,true);
                    }
                }
            }
            break;
            default:
                break;
        }
    }
}
