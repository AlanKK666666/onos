package nnnmc.seanet.controller.pofperf.testcase;

import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.jboss.netty.bootstrap.ServerBootstrap;
import org.jboss.netty.channel.Channel;

import org.jboss.netty.channel.ChannelHandlerContext;
import org.jboss.netty.channel.ChannelPipeline;
import org.jboss.netty.channel.ChannelPipelineFactory;
import org.jboss.netty.channel.Channels;
import org.jboss.netty.channel.ExceptionEvent;
import org.jboss.netty.channel.MessageEvent;
import org.jboss.netty.channel.socket.nio.NioServerSocketChannelFactory;
import org.jboss.netty.handler.timeout.IdleStateAwareChannelHandler;
import org.onosproject.floodlightpof.protocol.OFFeaturesRequest;
import org.onosproject.floodlightpof.protocol.OFHello;
import org.onosproject.floodlightpof.protocol.OFMessage;

import nnnmc.seanet.controller.pofperf.PofMessageDecoder;
import nnnmc.seanet.controller.pofperf.PofMessageEncoder;


public class Controller extends IdleStateAwareChannelHandler {

	@Override
	public void messageReceived(ChannelHandlerContext ctx, MessageEvent e) throws Exception {
		System.out.println("messageReceived = "+e.getMessage());
		
		List<OFMessage> msglist = (List<OFMessage>)e.getMessage();
		OFFeaturesRequest reaturesRequest=new OFFeaturesRequest();
		msglist.add(reaturesRequest);	
		

		ctx.getChannel().write(msglist);
	}
	

	@Override
	public void exceptionCaught(ChannelHandlerContext ctx, ExceptionEvent e) throws Exception {
		ctx.getChannel().close();
	}


	public static void main(String[] args) {
		ServerBootstrap bootstrap=null;
		try {
			ExecutorService bossExecutor = Executors.newFixedThreadPool(1);
			ExecutorService workerExecutor = Executors.newFixedThreadPool(1);
			bootstrap = new ServerBootstrap(new NioServerSocketChannelFactory(bossExecutor, workerExecutor));
			bootstrap.setOption("tcpNoDelay", true);

			bootstrap.setPipelineFactory(new ChannelPipelineFactory() {
				@Override
				public ChannelPipeline getPipeline() throws Exception {
					return Channels.pipeline(new PofMessageDecoder(), new PofMessageEncoder(), new Controller());
				}
			});
	        Channel channel = bootstrap.bind(new InetSocketAddress(6643));
	        channel.getCloseFuture().await();

		} catch (Exception e) {
			e.printStackTrace();
		}

	}

}
