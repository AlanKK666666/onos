package nnnmc.seanet.controller.hca.task;

import java.util.Iterator;
import java.util.TimerTask;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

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


/**
 * port 定时任务
 *
 * @author onos
 */
public class ConfigInfoTask {
	private static final Logger LOGGER = LoggerFactory.getLogger(ConfigInfoTask.class);
	private  ScheduledExecutorService executor;
	private static ObjectNode configInfo = new ObjectMapper().createObjectNode();	
	private TimerTask configInterfaces = new ConfigInfterfaceTask();
	private DeviceEvent event;
	private  ObjectNode deviceInfo = new ObjectMapper().createObjectNode();	
	private MasterEvent masterEvent;
	private Channel masterChannel;
	
	public  ScheduledExecutorService getExecutor() {
		return executor;
	}
	public  ConfigInfoTask setExecutor(ScheduledExecutorService executor) {
		this.executor = executor;
		return this;
	}
	
	public DeviceEvent getEvent() {
		return event;
	}
	public ConfigInfoTask setEvent(DeviceEvent event) {
		this.event = event;
		
		return this;
	}
	
	public MasterEvent getMasterEvent() {
		return masterEvent;
	}
	public ConfigInfoTask setMasterEvent(MasterEvent masterEvent) {
		this.masterEvent = masterEvent;	
		return this;
	}
	public void start() {
		if(executor != null) {
			LOGGER.info(" start ConfigInfoTask, delay os period 5s.");
			masterEvent.addListener(new MasterListener());
			event.addListener(new DeviceListener());
			executor.scheduleWithFixedDelay(configInterfaces, 0,5L, TimeUnit.SECONDS);
			
		}
	}

	/**
	 * 接口配置任务，从中心控制器获取接口信息，然后post到本地控制器
	 *
	 */
	class ConfigInfterfaceTask extends TimerTask {
        @Override
        public void run() {	    	
        	if(masterChannel != null && masterChannel.isConnected()) {
				String masterString = masterChannel.getRemoteAddress().toString().split(":")[0].split("/")[1];
				IpAddress ip = IpAddress.valueOf(masterString);
				if(ip.isIp4()){
					configInterfaces("https://"+masterString+":443/onos/v1/network/configuration/ports");
				}else if(ip.isIp6()){
					configInterfaces("https://["+masterString+"]:443/onos/v1/network/configuration/ports");
				}
        	}
        }
	}
	
	
	public class DeviceListener extends AbstractListener{
		@Override
		public void updateDevice(ObjectNode device) {
//			log.info("configgetdevice = "+device);
			deviceInfo = device;
			
		}
	}
	
	public class MasterListener extends AbstractListener{
		@Override
		public void updateMaster(Channel channel){
			masterChannel = channel;
		}
	}
	
	public void  configInterfaces(String url) {
		String resData = Util.getHttps(url);
		ObjectMapper mapper = new ObjectMapper();
		JsonNode ports;
		ObjectNode configPorts = mapper.createObjectNode();
		if(resData != null) {
			try {
				ports = mapper.readTree(resData);
				IpAddress ip = IpAddress.valueOf(Config.getCfgIp());
				if(!ports.isEmpty()) {
					Iterator<String> portSet = ports.fieldNames();
						String deviceId = deviceInfo.get("id").asText();
						while(portSet.hasNext()) {
							String port = portSet.next();
							if(port.split("/")[0].equals(deviceId)) {
								configPorts.put(port, ports.get(port));
							}
						}
						if(!configInfo.equals(configPorts)){
							LOGGER.info("configInfo : "+configPorts.toString());
							configInfo = configPorts;

							if(ip.isIp4()){
								Util.post("http://" + Config.getCfgIp() + ":18090/core_cfg/interfaces", configPorts.toString());
							}else if(ip.isIp6()){
								Util.post("http://[" + Config.getCfgIp() + "]:18090/core_cfg/interfaces", configPorts.toString());
							}
						}
				}else if(ports.isEmpty() && !configInfo.isEmpty()){
					LOGGER.info("ConfigInfoTask delete");
					if(ip.isIp4()){
						Util.post("http://" + Config.getCfgIp() + ":18090/core_cfg/interfaces","{}");
					}else if(ip.isIp6()){
						Util.post("http://[" + Config.getCfgIp() + "]:18090/core_cfg/interfaces","{}");
					}
					configInfo.removeAll();
				} 
			} catch (JsonMappingException e) {
				LOGGER.error(e.getMessage(), e);
			} catch (JsonProcessingException e) {
				LOGGER.error(e.getMessage(), e);
			}
		}
	}
}
