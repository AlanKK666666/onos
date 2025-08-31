package nnnmc.seanet.controller.hca;

import static java.util.concurrent.Executors.newSingleThreadScheduledExecutor;
import java.util.ArrayList;
import java.util.concurrent.ScheduledExecutorService;
import java.util.List;
import nnnmc.seanet.controller.hca.util.Util;
import nnnmc.seanet.controller.hca.task.ConfigInfoTask;
import nnnmc.seanet.controller.hca.task.DeviceInfoTask;
import nnnmc.seanet.controller.hca.task.TopoInfoTask;
import nnnmc.seanet.controller.hca.event.DeviceEvent;
import nnnmc.seanet.controller.hca.event.MasterEvent;

import org.apache.commons.collections.CollectionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


/**
 * HCA启动类
 *
 * 启动方式：
 * java -jar onos-apps-seanet-hca-2.3.0.jar -CTLP 6645 -CTL 127.0.0.1 -CFG 127.0.0.1 -CLUP 6643 -CLU 60.245.129.5
 *
 * @author luliangwei
 */
public class Hca {

	private static final Logger LOGGER = LoggerFactory.getLogger(Hca.class);
	private static ScheduledExecutorService executor;

	public static void main(String[] args) {
		List<String> commands = new ArrayList<String>();
		commands.add("if [ ! -d /opt/seanet/hca ];then");
		commands.add("mkdir /opt/seanet/hca");
		commands.add("fi");

		commands.add("if [ ! -d /opt/seanet/hca/logs ];then");
		commands.add("mkdir /opt/seanet/hca/logs");
		commands.add("fi");
		Util.executeNewFlow(commands);
		executor = newSingleThreadScheduledExecutor();
		configInputParams(args);

		DeviceEvent deviceEvent = new DeviceEvent();
		MasterEvent masterEvent = new MasterEvent();
		new DeviceInfoTask().setExecutor(executor).setEvent(deviceEvent).start();
		new ConfigInfoTask().setExecutor(executor).setEvent(deviceEvent).setMasterEvent(masterEvent).start();
		new TopoInfoTask().setExecutor(executor).setEvent(deviceEvent).setMasterEvent(masterEvent).start();
		new ChannelManager().setExecutor(executor).setDeviceEvent(deviceEvent).setMasterEvent(masterEvent).start();

	}

	/**
	 * 配置启动参数
	 * @param args	启动参数
	 */
	private static void configInputParams(String[] args) {
		if (args == null || args.length == 0) {
			LOGGER.error("hca start parameters is empty. args={}", args);
			return;
		}
		if("-CTLP".equals(args[0])) {
			Config.setLocalPort(Integer.parseInt(args[1]));
		}
		if("-CTL".equals(args[2])) {
			Config.setLocalIp(args[3]);
		}
		if("-CFG".equals(args[4])) {
			Config.setCfgIp(args[5]);
		}
		if("-CLUP".equals(args[6])) {
			Config.setControllerPort(Integer.parseInt(args[7]));
		}
		if("-CLU".equals(args[8])) {
			for(int i=9;i<args.length;i++) {
				Config.addCenterController(args[i]);
			}
		}
		LOGGER.info("HCA start parameters: {}", args);
	}
}
