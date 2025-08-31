package nnnmc.seanet.controller.hca.task;

import java.util.TimerTask;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;


import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import nnnmc.seanet.controller.hca.Config;
import nnnmc.seanet.controller.hca.event.DeviceEvent;

import nnnmc.seanet.controller.hca.util.Util;
import org.onlab.packet.IpAddress;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 设备信息任务
 *
 * @author onos
 */
public class DeviceInfoTask {
	private static final  Logger LOGGER = LoggerFactory.getLogger(DeviceInfoTask.class);
	private  ScheduledExecutorService executor;
	private  ObjectNode deviceInfo = new ObjectMapper().createObjectNode();
	private  TimerTask deviceInfoRunner = new DeviceInfoRunner();
	private DeviceEvent event;

	public  ScheduledExecutorService getExecutor() {
		return executor;
	}
	public nnnmc.seanet.controller.hca.task.DeviceInfoTask setExecutor(ScheduledExecutorService executor) {
		this.executor = executor;
		return this;
	}

	public DeviceEvent getEvent() {
		return event;
	}
	public nnnmc.seanet.controller.hca.task.DeviceInfoTask setEvent(DeviceEvent event) {
		this.event = event;
		return this;
	}
	public void start() {
		if(executor != null) {
			LOGGER.info("start DeviceInfoTask, delay 0s, period 5s");
			executor.scheduleAtFixedRate(deviceInfoRunner, 0,5L, TimeUnit.SECONDS);
		}
	}

	/**
	 * 设备信息处理任务
	 */
	class DeviceInfoRunner extends TimerTask {
		public DeviceInfoRunner() {};
		@Override
		public void run() {
			IpAddress ip = IpAddress.valueOf(Config.getCfgIp());
			if(ip.isIp4()){
				getDevice("http://" + Config.getCfgIp() + ":18091/core_devices/device");
			}else if(ip.isIp6()){
				getDevice("http://[" + Config.getCfgIp() + "]:18091/core_devices/device");
			}
		}
	}

	/**
	 * 从本地控制器获取设备信息
	 *
	 * @param url	本地控制器获取设备信息的路径
	 */
	public void  getDevice(String url) {
        String resData = Util.get(url);
        ObjectMapper mapper = new ObjectMapper();
        JsonNode deviceObject;
        if (resData != null) {
            try {
                deviceObject = mapper.readTree(resData);
                if (!deviceInfo.isEmpty() && deviceObject.isEmpty()) {
                    deviceInfo.removeAll();
                    event.setDevice(deviceInfo);
                } else if (deviceInfo.isEmpty() && !deviceObject.isEmpty()) {
                    deviceInfo = (ObjectNode) deviceObject;
                    event.setDevice(deviceInfo);
                    LOGGER.info("deviceInfo : " + deviceInfo.toString());
                }
            } catch (JsonMappingException e) {
                LOGGER.error(e.getMessage());
            } catch (JsonProcessingException e) {
                LOGGER.error(e.getMessage());
            }
        } else {
			LOGGER.warn("get devices info form URL={} returns null.", url);
		}
    }

}
