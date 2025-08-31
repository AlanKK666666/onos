package nnnmc.seanet.controller.pofperf.testcases.multicast;

import nnnmc.seanet.controller.pofperf.*;
import org.jboss.netty.bootstrap.ClientBootstrap;
import org.jboss.netty.channel.ChannelPipeline;
import org.jboss.netty.channel.ChannelPipelineFactory;
import org.jboss.netty.channel.Channels;
import org.jboss.netty.channel.socket.nio.NioClientSocketChannelFactory;
import org.onlab.packet.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.concurrent.Executors;

public class TestMulticastDevicesWithTopo {
    private static void joinAck(PofSwitchSimulator4Multicast s,Ip6Address dstIp,byte eid17,byte eid18,byte eid19) {
        System.out.println("send pkt-in join-ack begin");
        byte[] scmpIdJoinAck = new byte[]{0x00, 0x00, 0x22, 0x66,
                0x44, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x03,
                0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x00, 0x66,
                0x01, 0x02, 0x00, 0x00};
        scmpIdJoinAck[1] = (byte) scmpIdJoinAck.length;

        IPacket testJoinAck = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:42")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("::").toOctets())
                        .setDestinationAddress(dstIp.toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdJoinAck))
                );
        s.packetInPacket(testJoinAck.serialize(), (short) 0, (short) 6);
        System.out.println("send pkt-in join-ack end");
    }

    private static void graftOk(PofSwitchSimulator4Multicast s,Ip6Address srcIp,Ip6Address dstIp,byte eid17,byte eid18,byte eid19) {
        System.out.println("send pkt-in Graft-Ok begin");
        byte[] scmpIdGraftOk = new byte[]{0x00, 0x00, 0x22, 0x66,
                0x44, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x03,
                0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x00, 0x66,
                0x01, 0x03, 0x00, 0x00,
                0x00, 0x01, 0x00, 0x01, 0x00,
                0x00, 0x03, 0x00, 0x01, 0x02,
                0x00, 0x04, 0x00, 0x01, 0x00};
        scmpIdGraftOk[1] = (byte) scmpIdGraftOk.length;

        IPacket testPktGOK = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:42")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(srcIp.toOctets())
                        .setDestinationAddress(dstIp.toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdGraftOk))
                );
        s.packetInPacket(testPktGOK.serialize(), (short)2, (short)6);
        System.out.println("send pkt-in Graft-Ok end");
    }

    private static void gatewayAck(PofSwitchSimulator4Multicast s,Ip6Address dstIp,byte scmpType,byte eid17,byte eid18,byte eid19) {
        System.out.println("send pkt-in join-ack begin");
        byte[] scmpIdJoinAck = new byte[]{0x00, 0x00, 0x22, 0x66,
                0x44, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x03,
                0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x00, 0x66,
                0x01, scmpType, 0x00, 0x00};
        scmpIdJoinAck[1] = (byte) scmpIdJoinAck.length;

        IPacket testJoinAck = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:42")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("::").toOctets())
                        .setDestinationAddress(dstIp.toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdJoinAck))
                );
        s.packetInPacket(testJoinAck.serialize(), (short) 0, (short) 6);
        System.out.println("send pkt-in join-ack end");
    }

    private static void heartBeat(PofSwitchSimulator4Multicast s,Ip6Address dstIp,byte eid17,byte eid18,byte eid19) {
        System.out.println("send pkt-in heartBeat begin");
        byte[] scmpIdHeartBeatAck = new byte[]{0x00, 0x00, 0x22, 0x66,
                0x44, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x03,
                0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x00, 0x66,
                0x01, 0x07, 0x00, 0x00};
        scmpIdHeartBeatAck[1] = (byte) scmpIdHeartBeatAck.length;

        IPacket testHeartBeat = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:42")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("::").toOctets())
                        .setDestinationAddress(dstIp.toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdHeartBeatAck))
                );
        s.packetInPacket(testHeartBeat.serialize(), (short) 0, (short) 6);
        System.out.println("send pkt-in join-ack end");
    }

    private static void edgeTest(PofSwitchSimulator4Multicast s,Ip6Address dstIp,byte eid17,byte eid18,byte eid19) {
        System.out.println("edgeTest ");
        byte[] scmpIdReq = new byte[]{0x00, 0x00, 0x22, 0x66,
                0x44, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x03,
                0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x00, 0x66,
                0x01, 0x01, 0x00, 0x00,
                0x00, 0x00, 0x00, 0x10, 0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x01, 0x11,
                0x00, 0x02, 0x00, 0x10, 0x65, 0x66, 0x67, 0x68, 0x69, 0x43, 0x44, 0x45, 0x46, 0x47, 0x48, 0x61, 0x62, 0x63, 0x64, 0x65,
                0x00, 0x06, 0x00, 0x01, 0x01};
        scmpIdReq[1] = (byte) scmpIdReq.length;

        IPacket testPktReq = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:42")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("::").toOctets())
                        .setDestinationAddress(dstIp.toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdReq))
                );
        s.packetInPacket(testPktReq.serialize(), (short) 0, (short) 6);
        System.out.println("edgeTest end");
    }

    public static void main(String args[]) {
        ClientBootstrap bootstrap = null;
        try {
            PofPerfConfig config = new PofPerfConfig();
            config.setIp("192.168.9.158");

            bootstrap = new ClientBootstrap(new NioClientSocketChannelFactory(Executors.newCachedThreadPool(), Executors.newCachedThreadPool(), config.getThreads()));
            bootstrap.setPipelineFactory(new ChannelPipelineFactory() {
                @Override
                public ChannelPipeline getPipeline() throws Exception {
                    return Channels.pipeline(new PofMessageDecoder(), new PofMessageEncoder(), new PofChannelHandler());
                }
            });
            List<Ip6Address> ip6AddressList = new ArrayList<Ip6Address>();
            List<PofSwitchSimulator4Multicast> switchList = new ArrayList<PofSwitchSimulator4Multicast>();
            String ipv6Address = "2001::1005:";
            int testDeviceNum = 30;
            for(int j=1; j<testDeviceNum+1;j++) {
                String ipv6Str = ipv6Address+ Integer.toHexString(j);
                Ip6Address ip6Address=Ip6Address.valueOf(ipv6Str);
                System.out.println("ip6Address["+j+"]="+ipv6Str);
                PofSwitchSimulator4Multicast s = new PofSwitchSimulator4Multicast(bootstrap,config);
                s.setId(j);
                s.setIp6Address(ip6Address);
                switchList.add(s);
                ip6AddressList.add(ip6Address);
            }

/*
            Ip6Address ip6Address1 = Ip6Address.valueOf("2001:1::1");
            Ip6Address ip6Address2 = Ip6Address.valueOf("2001::1005:666");
            Ip6Address ip6Address3 = Ip6Address.valueOf("2001:3::1");

            PofSwitchSimulator4Multicast s1 = new PofSwitchSimulator4Multicast(bootstrap,config);
            PofSwitchSimulator4Multicast s2 = new PofSwitchSimulator4Multicast(bootstrap,config);
            PofSwitchSimulator4Multicast s3 = new PofSwitchSimulator4Multicast(bootstrap,config);
            s1.setId(1);
            s2.setId(2);
            s3.setId(3);
            s1.setIp6Address(ip6Address1);
            s2.setIp6Address(ip6Address2);
            s3.setIp6Address(ip6Address3);
            switchList.add(s1);
            switchList.add(s2);
            switchList.add(s3);

 */
//            s1.getPort(1).setObj(s2.getPort(1));
//            s2.getPort(1).setObj(s1.getPort(1));
//            s2.getPort(2).setObj(s3.getPort(1));
//            s3.getPort(1).setObj(s2.getPort(2));

            for(PofSwitch s:switchList) {
                s.start();
                try {
                    Thread.sleep(200);
                } catch (InterruptedException e) {
                    // TODO Auto-generated catch block
                    e.printStackTrace();
                }
            }

            Thread.sleep(5*1000L);
            Scanner scanner = new Scanner(System.in);
            System.out.println("send request ");
            scanner.nextLine();
            //send request to down node
            byte[] eid = new byte[3];
            int testeidnum = 20;
            for(int j=1+1;j<=testeidnum+1;j++) {
                eid[2] = (byte) (j & 0xff);
                eid[1] = (byte) ((j >> 8) & 0xff);
                eid[0] = (byte) ((j >> 16) & 0xff);
                System.out.println("**********send request eid:" + String.format("%02X ", eid[0]) + "+" + String.format("%02X ", eid[1]) + "+" + String.format("%02X ", eid[2]));

                edgeTest(switchList.get(0), ip6AddressList.get(0), eid[0],eid[1],eid[2]);
                Thread.sleep(2000);
                joinAck(switchList.get(0), ip6AddressList.get(0), eid[0],eid[1],eid[2]);
                graftOk(switchList.get(0), Ip6Address.valueOf("2001::1005:111"), ip6AddressList.get(0), eid[0],eid[1],eid[2]);
                gatewayAck(switchList.get(0), ip6AddressList.get(0), (byte) 0x04,eid[0],eid[1],eid[2]);
                //scanner.nextLine();
                //heartBeat(switchList.get(0), ip6AddressList.get(0), eid[0],eid[1],eid[2]);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

}
