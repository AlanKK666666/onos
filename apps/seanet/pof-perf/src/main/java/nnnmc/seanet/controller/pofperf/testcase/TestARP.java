package nnnmc.seanet.controller.pofperf.testcase;

import java.util.ArrayList;

import java.util.List;
import java.util.TimerTask;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import org.jboss.netty.bootstrap.ClientBootstrap;
import org.jboss.netty.channel.ChannelPipeline;
import org.jboss.netty.channel.ChannelPipelineFactory;
import org.jboss.netty.channel.Channels;
import org.jboss.netty.channel.socket.nio.NioClientSocketChannelFactory;
import org.onlab.packet.Ethernet;

import nnnmc.seanet.controller.pofperf.Host;
import nnnmc.seanet.controller.pofperf.PofChannelHandler;
import nnnmc.seanet.controller.pofperf.PofMessageDecoder;
import nnnmc.seanet.controller.pofperf.PofMessageEncoder;
import nnnmc.seanet.controller.pofperf.SimplePofSwitch;

public class TestARP {
	public static void main(String[] args) {
		List<String> controllerIps = new ArrayList<String>();
		controllerIps.add("192.168.9.225");

		ScheduledExecutorService executor = Executors.newScheduledThreadPool(1);
		ClientBootstrap bootstrap = null;
		try {
			bootstrap = new ClientBootstrap(new NioClientSocketChannelFactory(Executors.newCachedThreadPool(),
					Executors.newCachedThreadPool(), 1));
			bootstrap.setPipelineFactory(new ChannelPipelineFactory() {
				@Override
				public ChannelPipeline getPipeline() throws Exception {
					return Channels.pipeline(new PofMessageDecoder(), new PofMessageEncoder(), new PofChannelHandler());
				}
			});

			SimplePofSwitch sw = new SimplePofSwitch(1, 2, controllerIps, 6643, true, bootstrap);
			Host h1 = new Host("192.168.8.100","10:11:22:33:44:55");
			h1.setReplyArp(true);
			h1.connect(sw.getPort(0));

			Host h2 = new Host("192.168.8.200","20:11:22:33:44:55");
			h2.setReplyArp(true);
			h2.connect(sw.getPort(1));

			sw.start();

			executor.scheduleAtFixedRate(new TimerTask(){
				@Override
				public void run(){
					h1.arp(h2.getIp(),Ethernet.VLAN_UNTAGGED,Ethernet.VLAN_UNTAGGED);
					h2.arp(h1.getIp(),Ethernet.VLAN_UNTAGGED,Ethernet.VLAN_UNTAGGED);
				}
			}, 5, 5, TimeUnit.SECONDS);


			Thread.sleep(3600000);
			bootstrap.shutdown();
			executor.shutdown();
		} catch (Exception e) {
			e.printStackTrace();
		}

	}

}
