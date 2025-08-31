package nnnmc.seanet.controller;

import java.net.InetSocketAddress;

import org.jboss.netty.bootstrap.ServerBootstrap;
import org.jboss.netty.channel.group.DefaultChannelGroup;
import org.jboss.netty.channel.socket.nio.NioServerSocketChannelFactory;

public class SimpleController {

    public static void main(String []args){
        try {
            final ServerBootstrap bootstrap = new ServerBootstrap(new NioServerSocketChannelFactory());

            bootstrap.setOption("reuseAddr", true);
            bootstrap.setOption("child.keepAlive", true);
            bootstrap.setOption("child.tcpNoDelay", true);
            bootstrap.setOption("child.sendBufferSize", 1024*1024);
            bootstrap.setOption("child.receiveBufferSize", 1024*1024);
            
            
            bootstrap.setPipelineFactory(new PipelineFactory());
            DefaultChannelGroup cg = new DefaultChannelGroup();
            InetSocketAddress sa = new InetSocketAddress(6633);
            cg.add(bootstrap.bind(sa));
            System.out.println("Listening for switch connections on "+sa);
            

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
