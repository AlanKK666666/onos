package nnnmc.seanet.controller.pofperf.testcase;

import java.util.ArrayList;

import java.util.List;
import java.util.concurrent.Executors;

import org.jboss.netty.bootstrap.ClientBootstrap;
import org.jboss.netty.channel.ChannelPipeline;
import org.jboss.netty.channel.ChannelPipelineFactory;
import org.jboss.netty.channel.Channels;
import org.jboss.netty.channel.socket.nio.NioClientSocketChannelFactory;

import nnnmc.seanet.controller.pofperf.PofChannelHandler;
import nnnmc.seanet.controller.pofperf.PofMessageDecoder;
import nnnmc.seanet.controller.pofperf.PofMessageEncoder;
import nnnmc.seanet.controller.pofperf.SimplePofSwitch;

public class TestCluster {
	public static void main(String[] args) {
		List<String> controllerIps = new ArrayList<String>();
		controllerIps.add("192.168.186.152");
		controllerIps.add("192.168.186.153");
		controllerIps.add("192.168.186.154");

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
			sw.start();

			Thread.sleep(3600000);
			bootstrap.shutdown();
		} catch (Exception e) {
			e.printStackTrace();
		}

	}

}
