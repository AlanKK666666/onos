package nnnmc.seanet.controller.hca.task;

import java.util.TimerTask;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import nnnmc.seanet.controller.hca.util.DateUtil;
import org.jboss.netty.channel.Channel;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import nnnmc.seanet.controller.hca.Config;
import nnnmc.seanet.controller.hca.event.AbstractListener;
import nnnmc.seanet.controller.hca.event.DeviceEvent;
import nnnmc.seanet.controller.hca.event.MasterEvent;
import nnnmc.seanet.controller.hca.util.Util;
import org.onlab.packet.IpAddress;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

//TODO masterEvent deviceEvent

public class TopoInfoTask {
    Logger log = LoggerFactory.getLogger(TopoInfoTask.class);
    private ScheduledExecutorService executor;
    private static ObjectNode topoInfo = new ObjectMapper().createObjectNode();
    private TimerTask configTopo = new ConfigTopoTask();
    private DeviceEvent event;
    private ObjectNode deviceInfo = new ObjectMapper().createObjectNode();
    private MasterEvent masterEvent;
    private Channel masterChannel;

    public ScheduledExecutorService getExecutor() {
        return executor;
    }

    public TopoInfoTask setExecutor(ScheduledExecutorService executor) {
        this.executor = executor;
        return this;
    }

    public DeviceEvent getEvent() {
        return event;
    }

    public TopoInfoTask setEvent(DeviceEvent event) {
        this.event = event;

        return this;
    }

    public MasterEvent getMasterEvent() {
        return masterEvent;
    }

    public TopoInfoTask setMasterEvent(MasterEvent masterEvent) {
        this.masterEvent = masterEvent;
        return this;
    }

    public void start() {
        if (executor != null) {
            log.info("start TopoInfoTask");
            masterEvent.addListener(new MasterListener());
            event.addListener(new DeviceListener());
            executor.scheduleWithFixedDelay(configTopo, 0, 30L, TimeUnit.SECONDS);

        }
    }

    /**
     * topo 配置任务，从中心获取拓扑信息，然后post到本地控制器
     */
    class ConfigTopoTask extends TimerTask {
        @Override
        public void run() {
            if (masterChannel != null && masterChannel.isConnected()) {
                String masterString = masterChannel.getRemoteAddress().toString().split(":")[0].split("/")[1];
                IpAddress ip = IpAddress.valueOf(masterString);
                String dpid = deviceInfo.get("id").asText();
                if (ip.isIp4()) {
                    configTopo("https://" + masterString + ":443/onos/app/overlay/topologyIds/" + dpid);
                } else if (ip.isIp6()) {
                    configTopo("https://[" + masterString + "]:443/onos/app/overlay/topologyIds/" + dpid);
                }
            }
        }
    }


    public class DeviceListener extends AbstractListener {
        @Override
        public void updateDevice(ObjectNode device) {
//			System.out.print("\nconfiggetdevice = "+device);
            deviceInfo = device;

        }
    }

    public class MasterListener extends AbstractListener {
        @Override
        public void updateMaster(Channel channel) {
            masterChannel = channel;
        }
    }

    public void configTopo(String url) {
        log.info("configTopo url : " + url + "\n");
        String resData = Util.getHttps(url);
        ObjectMapper mapper = new ObjectMapper();
        JsonNode topos;
        ObjectNode configTopos = mapper.createObjectNode();
        if (resData != null) {
            try {
                topos = mapper.readTree(resData);
                IpAddress ip = IpAddress.valueOf(Config.getCfgIp());
                if (!topos.isEmpty()) {
                    configTopos.put("topology", topos);
                    if (!topoInfo.equals(configTopos)) {
                        log.info("topo changed, odl topo:{} \n, new topo:{}", topoInfo, configTopos);
                        topoInfo = (ObjectNode) configTopos;
                        if (ip.isIp4()) {
                            Util.post("http://" + Config.getCfgIp() + ":18090/core_cfg/topology", configTopos.toString());
                            log.info("ipv4 cfgposted\n");
                        } else if (ip.isIp6()) {

                            Util.post("http://[" + Config.getCfgIp() + "]:18090/core_cfg/topology", configTopos.toString());
                            log.info("ipv6 cfgposted\n");
                        }
                    }
                } else if (topos.isEmpty() && !topoInfo.isEmpty()) {
                    log.info(" delete oldtopo");
                    if (ip.isIp4()) {
                        Util.post("http://" + Config.getCfgIp() + ":18090/core_cfg/topology", "{}");
                    } else if (ip.isIp6()) {
                        Util.post("http://[" + Config.getCfgIp() + "]:18090/core_cfg/topology", "{}");
                    }
                    topoInfo.removeAll();
                }
            } catch (JsonMappingException e) {
                log.error(e.getMessage(), e);
            } catch (JsonProcessingException e) {
                log.error(e.getMessage(), e);
            } catch (Exception e) {
                log.error(e.getMessage(), e);
            }
        }
    }
}
