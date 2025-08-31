package nnnmc.seanet.controller.pofperf.testcases.multicast;

import nnnmc.seanet.controller.pofperf.*;
import org.jboss.netty.bootstrap.ClientBootstrap;
import org.jboss.netty.channel.ChannelPipeline;
import org.jboss.netty.channel.ChannelPipelineFactory;
import org.jboss.netty.channel.Channels;
import org.jboss.netty.channel.socket.nio.NioClientSocketChannelFactory;
import org.onlab.packet.*;

import java.util.Scanner;
import java.util.concurrent.Executors;

public class TestMulticastFun {
    private static void upstreamMsgs(PofSwitch s,byte eid17,byte eid18,byte eid19) {
        System.out.println("upstreamMsgs begin");
        System.out.println("send pkt-in join-ack begin");
        byte[] scmpIdJoinAck = new byte[]{0x00, 0x00, 0x2c, 0x40,
                0x20, 0x06, 0x44, 0x00,
                0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x00, 0x66,
                0x01, 0x02, 0x00, 0x00};
        scmpIdJoinAck[1] = (byte) scmpIdJoinAck.length;

        IPacket testJoinAck = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:42")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("2001::1005:111").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdJoinAck))
                );
        s.packetInPacket(testJoinAck.serialize(), (short) 2, (short) 6);
        System.out.println("send pkt-in join-ack end");

        System.out.println("send pkt-in Graft-Ok begin");
        byte[] scmpIdGraftOk = new byte[]{0x00, 0x00, 0x2c, 0x40,
                0x20, 0x06, 0x44, 0x00,
                0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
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
                        .setSourceAddress(Ip6Address.valueOf("2001::1005:777").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdGraftOk))
                );
        s.packetInPacket(testPktGOK.serialize(), (short) 2, (short) 6);
        System.out.println("send pkt-in Graft-Ok end");

        System.out.println("send pkt-in Graft-Indirect begin");
        byte[] scmpIdGraftIndirect = new byte[]{0x00, 0x00, 0x2c, 0x40,
                0x20, 0x06, 0x44, 0x00,
                0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x00, 0x66,
                0x01, 0x03, 0x00, 0x00,
                0x00, 0x01, 0x00, 0x01, 0x00,
                0x00, 0x03, 0x00, 0x01, 0x02,
                0x00, 0x04, 0x00, 0x01, 0x01};
        scmpIdGraftIndirect[1] = (byte) scmpIdGraftIndirect.length;

        IPacket testPktGIndirect = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:42")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("2001::1005:777").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdGraftIndirect))
                );
        s.packetInPacket(testPktGIndirect.serialize(), (short) 3, (short) 6);
        System.out.println("send pkt-in Graft-Indirect end");


        System.out.println("send pkt-in Graft-FAIL begin");
        byte[] scmpIdGraftFail = new byte[]{0x00, 0x00, 0x2c, 0x40,
                0x20, 0x06, 0x44, 0x00,
                0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x00, 0x66,
                0x01, 0x03, 0x00, 0x00,
                0x00, 0x01, 0x00, 0x01, 0x00,
                0x00, 0x03, 0x00, 0x01, 0x02,
                0x00, 0x04, 0x00, 0x01, 0x02};
        scmpIdGraftFail[1] = (byte) scmpIdGraftFail.length;

        IPacket testPktGFAIL = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:42")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("2001::1005:777").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdGraftFail))
                );
        s.packetInPacket(testPktGFAIL.serialize(), (short) 2, (short) 6);
        System.out.println("send pkt-in Graft-FAIL end");


        // enter = scanner.nextLine();
        System.out.println("send pkt-in leave-ack begin");
        byte[] scmpIdLeaveAck = new byte[]{0x00, 0x00, 0x2c, 0x40,
                0x20, 0x06, 0x44, 0x00,
                0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x00, 0x66,
                0x01, 0x06, 0x00, 0x00};
        scmpIdLeaveAck[1] = (byte) scmpIdLeaveAck.length;

        IPacket testLeaveAck = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:42")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("::").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdLeaveAck))
                );
        s.packetInPacket(testLeaveAck.serialize(), (short) 1, (short) 6);
        System.out.println("send pkt-in leave-ack end");
        System.out.println("upstreamMsgs end");
    }

    private static void downstreamMsgs(PofSwitch s,byte eid17,byte eid18,byte eid19) {
        System.out.println("downstreamMsgs begin");
        System.out.println("send pkt-in-graft-ack begin");
        byte[] scmpIdGraftAck = new byte[]{0x00, 0x00, 0x2c, 0x40,
                0x20, 0x06, 0x44, 0x00,
                0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x00, 0x66,
                0x01, 0x04, 0x00, 0x00,
                0x00, 0x00, 0x00, 0x10, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x77,
                0x00, 0x02, 0x00, 0x10, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x77, 0x77,
                0x00, 0x06, 0x00, 0x01, 0x01};
        scmpIdGraftAck[1] = (byte) scmpIdGraftAck.length;

        IPacket testPktGraftAck = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:42")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("2001::1005:333").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdGraftAck))
                );
        s.packetInPacket(testPktGraftAck.serialize(), (short) 1, (short) 6);
        System.out.println("send pkt-in graft-ack end");

        System.out.println("send pkt-in-join begin");
        byte[] scmpIdJoin = new byte[]{0x00, 0x00, 0x2c, 0x40,
                0x20, 0x06, 0x44, 0x00,
                0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x01, 0x11,
                0x01, 0x01, 0x00, 0x00,
                0x00, 0x01, 0x00, 0x01, 0x00,
                0x00, 0x02, 0x00, 0x10, 0x65, 0x66, 0x67, 0x68, 0x69, 0x43, 0x44, 0x45, 0x46, 0x47, 0x48, 0x61, 0x62, 0x63, 0x64, 0x65,
                0x00, 0x05, 0x00, 0x01, 0x00,
                0x00, 0x06, 0x00, 0x01, 0x01};
        scmpIdJoin[1] = (byte) scmpIdJoin.length;

        IPacket testPktJoin = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:44")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("2001::1005:777").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdJoin))
                );
        s.packetInPacket(testPktJoin.serialize(), (short) 3, (short) 6);
        System.out.println("send pkt-in-join end");

        System.out.println("send pkt-in-prune-ack begin");
        byte[] scmpIdPruneAck = new byte[]{0x00, 0x00, 0x2c, 0x40,
                0x20, 0x06, 0x44, 0x00,
                0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x00, 0x66,
                0x01, 0x05, 0x00, 0x00,
                0x00, 0x01, 0x00, 0x01, 0x00};
        scmpIdPruneAck[1] = (byte) scmpIdPruneAck.length;

        IPacket testPktPruneAck = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:42")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("2001::1005:333").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdPruneAck))
                );
        s.packetInPacket(testPktPruneAck.serialize(), (short) 1, (short) 6);
        System.out.println("send pkt-in prune-ack end");

        System.out.println("downstreamMsgs end");
    }

    private static void otherMsgs(PofSwitch s,byte eid17,byte eid18,byte eid19){

        Scanner scanner = new Scanner(System.in);
        String enter = scanner.nextLine();

        upstreamMsgs(s,eid17,eid18,eid19);
        downstreamMsgs(s,eid17,eid18,eid19);

    }

    private static void joinAck(PofSwitch s,byte eid17,byte eid18,byte eid19) {
        // System.out.println("send pkt-in join-ack begin");
        byte[] scmpIdJoinAck = new byte[]{0x00, 0x00, 0x2c, 0x40,
                0x20, 0x06, 0x44, 0x00,
                0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x00, 0x66,
                0x01, 0x02, 0x00, 0x00};
        scmpIdJoinAck[1] = (byte) scmpIdJoinAck.length;

        IPacket testJoinAck = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:42")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("2001::1005:111").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdJoinAck))
                );
        s.packetInPacket(testJoinAck.serialize(), (short) 2, (short) 6);
        //System.out.println("send pkt-in join-ack end");
    }

    private static void graftOk(PofSwitch s,byte eid17,byte eid18,byte eid19) {
        // System.out.println("send pkt-in Graft-Ok begin");
        byte[] scmpIdGraftOk = new byte[]{0x00, 0x00, 0x2c, 0x40,
                0x20, 0x06, 0x44, 0x00,
                0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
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
                        .setSourceAddress(Ip6Address.valueOf("2001::1005:111").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdGraftOk))
                );
        s.packetInPacket(testPktGOK.serialize(), (short)2, (short)6);
        //System.out.println("send pkt-in Graft-Ok end");
    }

    private static void graftFailed(PofSwitch s,byte eid17,byte eid18,byte eid19) {
        // System.out.println("send pkt-in Graft-Ok begin");
        byte[] scmpIdGraftOk = new byte[]{0x00, 0x00, 0x2c, 0x40,
                0x20, 0x06, 0x44, 0x00,
                0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x00, 0x66,
                0x01, 0x03, 0x00, 0x00,
                0x00, 0x01, 0x00, 0x01, 0x00,
                0x00, 0x03, 0x00, 0x01, 0x02,
                0x00, 0x04, 0x00, 0x01, 0x02};
        scmpIdGraftOk[1] = (byte) scmpIdGraftOk.length;

        IPacket testPktGOK = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:42")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("2001::1005:111").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdGraftOk))
                );
        s.packetInPacket(testPktGOK.serialize(), (short)2, (short)6);
        //System.out.println("send pkt-in Graft-Ok end");
    }

    private static void gatewayAck(PofSwitch s,byte scmpType,byte eid17,byte eid18,byte eid19) {
        // System.out.println("send pkt-in join-ack begin");
        byte[] scmpIdJoinAck = new byte[]{0x00, 0x00, 0x2c, 0x40,
                0x20, 0x06, 0x44, 0x00,
                0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x00, 0x66,
                0x01, scmpType, 0x00, 0x00};
        scmpIdJoinAck[1] = (byte) scmpIdJoinAck.length;

        IPacket testJoinAck = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:42")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("::").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdJoinAck))
                );
        s.packetInPacket(testJoinAck.serialize(), (short) 0, (short) 6);
        //System.out.println("send pkt-in join-ack end");
    }

    private static void heartBeat(PofSwitch s,byte eid17,byte eid18,byte eid19) {
        // System.out.println("send pkt-in heartBeat begin");
        byte[] scmpIdHeartBeatAck = new byte[]{0x00, 0x00, 0x2c, 0x40,
                0x20, 0x06, 0x44, 0x00,
                0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x00, 0x66,
                0x01, 0x07, 0x00, 0x00};
        scmpIdHeartBeatAck[1] = (byte) scmpIdHeartBeatAck.length;

        IPacket testHeartBeat = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:42")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("2001::1005:777").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdHeartBeatAck))
                );
        s.packetInPacket(testHeartBeat.serialize(), (short) 3, (short) 6);
        //System.out.println("send pkt-in join-ack end");
    }

    private static void edgeTest(PofSwitch s, byte eid17, byte eid18, byte eid19) {

        // Scanner scanner = new Scanner(System.in);
        // String enter = scanner.nextLine();


        // System.out.println("send pkt-in-request begin");
        byte[] scmpIdReq = new byte[]{0x00, 0x00, 0x2c, 0x40,
                0x20, 0x06, 0x44, 0x00,
                0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x00, 0x66,
                0x01, 0x01, 0x00, 0x00,
                0x00, 0x00, 0x00, 0x10, 0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x01, 0x11,
                0x00, 0x02, 0x00, 0x10, 0x65, 0x66, 0x67, 0x68, 0x69, 0x43, 0x44, 0x45, 0x46, 0x47, 0x48, 0x61, 0x62, 0x63, 0x64, 0x65,
                0x00, 0x06, 0x00, 0x01, 0x01};
        scmpIdReq[2] = (byte) scmpIdReq.length;

        IPacket testPktReq = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:42")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("::").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdReq))
                );
        s.packetInPacket(testPktReq.serialize(), (short) 0, (short) 6);
        //System.out.println("send pkt-in-request end");


/*
        //enter = scanner.nextLine();
        System.out.println("send pkt-in-join-guolu begin");
        byte[] scmpIdJoin = new byte[]{0x00, 0x00, 0x2c, 0x40,
                0x20, 0x06, 0x44, 0x00,
                0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x00, 0x66,
                0x01, 0x01, 0x00, 0x00,
                0x00, 0x01, 0x00, 0x01, 0x00,
                0x00, 0x02, 0x00, 0x10, 0x65, 0x66, 0x67, 0x68, 0x69, 0x43, 0x44, 0x45, 0x46, 0x47, 0x48, 0x61, 0x62, 0x63, 0x64, 0x65,
                0x00, 0x05, 0x00, 0x01, 0x00,
                0x00, 0x06, 0x00, 0x01, 0x01};
        scmpIdJoin[1] = (byte) scmpIdJoin.length;

        IPacket testPktJoin = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:44")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("2001::1005:777").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdJoin))
                );
        s.packetInPacket(testPktJoin.serialize(), (short) 3, (short) 6);
        System.out.println("send pkt-in-join-guolu end");
/*
        enter = scanner.nextLine();
        System.out.println("send pkt-in-graft-ack begin");
        byte[] scmpIdGraftAck = new byte[]{0x00, 0x00, 0x2c, 0x40,
                0x20, 0x06, 0x44, 0x00,
                0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x00, 0x66,
                0x01, 0x04, 0x00, 0x00,
                0x00, 0x00, 0x00, 0x10, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x77,
                0x00, 0x02, 0x00, 0x10, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x77, 0x77,
                0x00, 0x06, 0x00, 0x01, 0x01};
        scmpIdGraftAck[1] = (byte) scmpIdGraftAck.length;

        IPacket testPktGraftAck = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:42")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("2001::1005:777").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdGraftAck))
                );
        s.packetInPacket(testPktGraftAck.serialize(), (short)3, (short)6);
        System.out.println("send pkt-in-graft-ack end");


 */

        //upstreamMsgs(s,eidlast);
/*
            enter = scanner.nextLine();
            System.out.println("send pkt-in Graft-fail begin");
            byte[] scmpIdGraftfail = new byte[]{0x00, 0x00, 0x2c, 0x40,
                    0x20, 0x06, 0x44, 0x00,
                    0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                    // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                    0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x00, 0x66,
                    0x01, 0x03, 0x00, 0x00,
                    0x00, 0x01, 0x00, 0x01, 0x00,
                    0x00, 0x03, 0x00, 0x01, 0x02,
                    0x00, 0x04, 0x00, 0x01, 0x02};
            scmpIdGraftfail[1] = (byte) scmpIdGraftfail.length;

            IPacket testPktGFail = new Ethernet()
                    .setDestinationMACAddress("70:f9:6d:59:47:42")
                    .setSourceMACAddress("20:0d:b0:ca:29:7d")
                    .setEtherType(Ethernet.TYPE_IPV6)
                    .setPayload(new IPv6()
                            .setSourceAddress(Ip6Address.valueOf("2001::1005:111").toOctets())
                            .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                            .setNextHeader((byte) 0x92)
                            .setPayload(new Data(scmpIdGraftfail))
                    );
            s.packetInPacket(testPktGFail.serialize(), (short)2, (short)6);
            System.out.println("send pkt-in Graft-fail end");
/*



            System.out.println("send pkt-in-graft-ack begin");
            byte[] scmpIdGraftAck = new byte[]{0x00, 0x00, 0x2c, 0x40,
                    0x20, 0x06, 0x44, 0x00,
                    0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                    // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                    0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x00, 0x66,
                    0x01, 0x04, 0x00, 0x00,
                    0x00, 0x00, 0x00, 0x10, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x77,
                    0x00, 0x02, 0x00, 0x10, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x77, 0x77,
                    0x00, 0x06, 0x00, 0x01, 0x01};
            scmpIdGraftAck[1] = (byte) scmpIdGraftAck.length;

            IPacket testPktGraftAck = new Ethernet()
                    .setDestinationMACAddress("70:f9:6d:59:47:42")
                    .setSourceMACAddress("20:0d:b0:ca:29:7d")
                    .setEtherType(Ethernet.TYPE_IPV6)
                    .setPayload(new IPv6()
                            .setSourceAddress(Ip6Address.valueOf("2001::1005:777").toOctets())
                            .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                            .setNextHeader((byte) 0x92)
                            .setPayload(new Data(scmpIdGraftAck))
                    );
            s.packetInPacket(testPktGraftAck.serialize(), (short)3, (short)6);
            System.out.println("send pkt-in-graft-ack end");

*/

/*
            enter = scanner.nextLine();
            System.out.println("send pkt-in Graft-indirect begin");
            byte[] scmpIdGraftOk = new byte[]{0x00, 0x00, 0x2c, 0x40,
                    0x20, 0x06, 0x44, 0x00,
                    0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                    // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                    0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x00, 0x66,
                    0x01, 0x03, 0x00, 0x00,
                    0x00, 0x01, 0x00, 0x01, 0x00,
                    0x00, 0x03, 0x00, 0x01, 0x02,
                    0x00, 0x04, 0x00, 0x01, 0x01};
            scmpIdGraftOk[1] = (byte) scmpIdGraftOk.length;

            IPacket testPktGOK = new Ethernet()
                    .setDestinationMACAddress("70:f9:6d:59:47:42")
                    .setSourceMACAddress("20:0d:b0:ca:29:7d")
                    .setEtherType(Ethernet.TYPE_IPV6)
                    .setPayload(new IPv6()
                            .setSourceAddress(Ip6Address.valueOf("2001::1005:111").toOctets())
                            .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                            .setNextHeader((byte) 0x92)
                            .setPayload(new Data(scmpIdGraftOk))
                    );
            s.packetInPacket(testPktGOK.serialize(), (short)2, (short)6);
            System.out.println("send pkt-in Graft-indirect end");

            enter = scanner.nextLine();
            System.out.println("send pkt-in join-ack begin");
            IPacket testJoinAck1 = new Ethernet()
                    .setDestinationMACAddress("70:f9:6d:59:47:42")
                    .setSourceMACAddress("20:0d:b0:ca:29:7d")
                    .setEtherType(Ethernet.TYPE_IPV6)
                    .setPayload(new IPv6()
                            .setSourceAddress(Ip6Address.valueOf("2001::1005:333").toOctets())
                            .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                            .setNextHeader((byte) 0x92)
                            .setPayload(new Data(scmpIdJoinAck))
                    );
            s.packetInPacket(testJoinAck1.serialize(), (short) 2, (short) 6);
            System.out.println("send pkt-in join-ack end");



            enter = scanner.nextLine();
            System.out.println("send pkt-in Graft-Ok begin");
            byte[] scmpIdGraftOk = new byte[]{0x00, 0x00, 0x2c, 0x40,
                    0x20, 0x06, 0x44, 0x00,
                    0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                    // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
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
                            .setSourceAddress(Ip6Address.valueOf("2001::1005:111").toOctets())
                            .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                            .setNextHeader((byte) 0x92)
                            .setPayload(new Data(scmpIdGraftOk))
                    );
            s.packetInPacket(testPktGOK.serialize(), (short)2, (short)6);
            System.out.println("send pkt-in Graft-Ok end");

 */
/*
            enter = scanner.nextLine();
            System.out.println("send pkt-in-join-guolu begin");
            byte[] scmpIdJoin = new byte[]{0x00, 0x00, 0x2c, 0x40,
                    0x20, 0x06, 0x44, 0x00,
                    0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                    // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                    0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x01, 0x11,
                    0x01, 0x01, 0x00, 0x00,
                    0x00, 0x01, 0x00, 0x01, 0x00,
                    0x00, 0x02, 0x00, 0x10, 0x65, 0x66, 0x67, 0x68, 0x69, 0x43, 0x44, 0x45, 0x46, 0x47, 0x48, 0x61, 0x62, 0x63, 0x64, 0x65,
                    0x00, 0x05, 0x00, 0x01, 0x00,
                    0x00, 0x06, 0x00, 0x01, 0x01};
            scmpIdJoin[1] = (byte) scmpIdJoin.length;

            IPacket testPktJoin = new Ethernet()
                    .setDestinationMACAddress("70:f9:6d:59:47:44")
                    .setSourceMACAddress("20:0d:b0:ca:29:7d")
                    .setEtherType(Ethernet.TYPE_IPV6)
                    .setPayload(new IPv6()
                            .setSourceAddress(Ip6Address.valueOf("2001::1005:777").toOctets())
                            .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                            .setNextHeader((byte) 0x92)
                            .setPayload(new Data(scmpIdJoin))
                    );
            s.packetInPacket(testPktJoin.serialize(), (short) 3, (short) 6);
            System.out.println("send pkt-in-join-guolu end");



            System.out.println("send pkt-in-graft-ack begin");
            byte[] scmpIdGraftAck = new byte[]{0x00, 0x00, 0x2c, 0x40,
                    0x20, 0x06, 0x44, 0x00,
                    0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                    // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                    0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x00, 0x66,
                    0x01, 0x04, 0x00, 0x00,
                    0x00, 0x00, 0x00, 0x10, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x77,
                    0x00, 0x02, 0x00, 0x10, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x77, 0x77,
                    0x00, 0x06, 0x00, 0x01, 0x01};
            scmpIdGraftAck[1] = (byte) scmpIdGraftAck.length;

            IPacket testPktGraftAck = new Ethernet()
                    .setDestinationMACAddress("70:f9:6d:59:47:42")
                    .setSourceMACAddress("20:0d:b0:ca:29:7d")
                    .setEtherType(Ethernet.TYPE_IPV6)
                    .setPayload(new IPv6()
                            .setSourceAddress(Ip6Address.valueOf("2001::1005:777").toOctets())
                            .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                            .setNextHeader((byte) 0x92)
                            .setPayload(new Data(scmpIdGraftAck))
                    );
            s.packetInPacket(testPktGraftAck.serialize(), (short)3, (short)6);
            System.out.println("send pkt-in-graft-ack end");


            enter = scanner.nextLine();
            System.out.println("send pkt-in Graft-indirect begin");
            byte[] scmpIdGraftOk = new byte[]{0x00, 0x00, 0x2c, 0x40,
                    0x20, 0x06, 0x44, 0x00,
                    0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                    // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                    0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x00, 0x66,
                    0x01, 0x03, 0x00, 0x00,
                    0x00, 0x01, 0x00, 0x01, 0x00,
                    0x00, 0x03, 0x00, 0x01, 0x02,
                    0x00, 0x04, 0x00, 0x01, 0x01};
            scmpIdGraftOk[1] = (byte) scmpIdGraftOk.length;

            IPacket testPktGOK = new Ethernet()
                    .setDestinationMACAddress("70:f9:6d:59:47:42")
                    .setSourceMACAddress("20:0d:b0:ca:29:7d")
                    .setEtherType(Ethernet.TYPE_IPV6)
                    .setPayload(new IPv6()
                            .setSourceAddress(Ip6Address.valueOf("2001::1005:111").toOctets())
                            .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                            .setNextHeader((byte) 0x92)
                            .setPayload(new Data(scmpIdGraftOk))
                    );
            s.packetInPacket(testPktGOK.serialize(), (short)2, (short)6);
            System.out.println("send pkt-in Graft-indirect end");


            enter = scanner.nextLine();
            System.out.println("send pkt-in join-indirect-ack end");
            IPacket testJoinIndirectAck = new Ethernet()
                    .setDestinationMACAddress("70:f9:6d:59:47:42")
                    .setSourceMACAddress("20:0d:b0:ca:29:7d")
                    .setEtherType(Ethernet.TYPE_IPV6)
                    .setPayload(new IPv6()
                            .setSourceAddress(Ip6Address.valueOf("2001::1005:333").toOctets())
                            .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                            .setNextHeader((byte) 0x92)
                            .setPayload(new Data(scmpIdJoinAck))
                    );
            s.packetInPacket(testJoinIndirectAck.serialize(), (short) 2, (short) 6);
            System.out.println("send pkt-in join-indirect-ack end");
*/


/*
            //enter = scanner.nextLine();
            System.out.println("send pkt-in-join-guolu begin");
            byte[] scmpIdJoin = new byte[]{0x00, 0x00, 0x2c, 0x40,
                    0x20, 0x06, 0x44, 0x00,
                    0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                    // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                    0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x01, 0x11,
                    0x01, 0x01, 0x00, 0x00,
                    0x00, 0x01, 0x00, 0x01, 0x00,
                    0x00, 0x02, 0x00, 0x10, 0x65, 0x66, 0x67, 0x68, 0x69, 0x43, 0x44, 0x45, 0x46, 0x47, 0x48, 0x61, 0x62, 0x63, 0x64, 0x65,
                    0x00, 0x05, 0x00, 0x01, 0x00,
                    0x00, 0x06, 0x00, 0x01, 0x01};
            scmpIdJoin[1] = (byte) scmpIdJoin.length;

            IPacket testPktJoin = new Ethernet()
                    .setDestinationMACAddress("70:f9:6d:59:47:44")
                    .setSourceMACAddress("20:0d:b0:ca:29:7d")
                    .setEtherType(Ethernet.TYPE_IPV6)
                    .setPayload(new IPv6()
                            .setSourceAddress(Ip6Address.valueOf("2001::1005:777").toOctets())
                            .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                            .setNextHeader((byte) 0x92)
                            .setPayload(new Data(scmpIdJoin))
                    );
            s.packetInPacket(testPktJoin.serialize(), (short) 3, (short) 6);
            System.out.println("send pkt-in-join-guolu end");


 */
/*
            enter = scanner.nextLine();
            System.out.println("send pkt-in Graft-indirect begin");
            byte[] scmpIdGraftOk = new byte[]{0x00, 0x00, 0x2c, 0x40,
                    0x20, 0x06, 0x44, 0x00,
                    0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                    // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                    0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x00, 0x66,
                    0x01, 0x03, 0x00, 0x00,
                    0x00, 0x01, 0x00, 0x01, 0x00,
                    0x00, 0x03, 0x00, 0x01, 0x02,
                    0x00, 0x04, 0x00, 0x01, 0x01};
            scmpIdGraftOk[1] = (byte) scmpIdGraftOk.length;

            IPacket testPktGOK = new Ethernet()
                    .setDestinationMACAddress("70:f9:6d:59:47:42")
                    .setSourceMACAddress("20:0d:b0:ca:29:7d")
                    .setEtherType(Ethernet.TYPE_IPV6)
                    .setPayload(new IPv6()
                            .setSourceAddress(Ip6Address.valueOf("2001::1005:111").toOctets())
                            .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                            .setNextHeader((byte) 0x92)
                            .setPayload(new Data(scmpIdGraftOk))
                    );
            s.packetInPacket(testPktGOK.serialize(), (short)2, (short)6);
            System.out.println("send pkt-in Graft-indirect end");


            enter = scanner.nextLine();
            System.out.println("send pkt-in Graft-Ok begin");
            byte[] scmpIdGraftOk = new byte[]{0x00, 0x00, 0x2c, 0x40,
                      0x20, 0x06, 0x44, 0x00,
                      0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                      // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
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
                            .setSourceAddress(Ip6Address.valueOf("2001::1005:111").toOctets())
                            .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                            .setNextHeader((byte) 0x92)
                            .setPayload(new Data(scmpIdGraftOk))
                    );
            s.packetInPacket(testPktGOK.serialize(), (short)2, (short)6);
            System.out.println("send pkt-in Graft-Ok end");


            System.out.println("send pkt-in-graft-ack begin");
            byte[] scmpIdGraftAck = new byte[]{0x00, 0x00, 0x2c, 0x40,
                    0x20, 0x06, 0x44, 0x00,
                    0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                    // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                    0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x00, 0x66,
                    0x01, 0x04, 0x00, 0x00,
                    0x00, 0x00, 0x00, 0x10, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x77,
                    0x00, 0x02, 0x00, 0x10, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x77, 0x77,
                    0x00, 0x06, 0x00, 0x01, 0x01};
            scmpIdGraftAck[1] = (byte) scmpIdGraftAck.length;

            IPacket testPktGraftAck = new Ethernet()
                    .setDestinationMACAddress("70:f9:6d:59:47:42")
                    .setSourceMACAddress("20:0d:b0:ca:29:7d")
                    .setEtherType(Ethernet.TYPE_IPV6)
                    .setPayload(new IPv6()
                            .setSourceAddress(Ip6Address.valueOf("::").toOctets())
                            .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                            .setNextHeader((byte) 0x92)
                            .setPayload(new Data(scmpIdGraftAck))
                    );
            s.packetInPacket(testPktGraftAck.serialize(), (short)0, (short)6);
            System.out.println("send pkt-in-graft-ack end");

 */

        /*
        enter = scanner.nextLine();
        System.out.println("send pkt-in-leave begin");
        byte[] scmpIdLeave = new byte[]{0x00, 0x00, 0x2c, 0x40,
                0x20, 0x06, 0x44, 0x00,
                0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x00, 0x66,
                0x01, 0x05, 0x00, 0x00,
                0x00, 0x01, 0x00, 0x01, 0x00};
        scmpIdLeave[1] = (byte) scmpIdLeave.length;

        IPacket testPktLeave = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:42")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("::").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdLeave))
                );
        s.packetInPacket(testPktLeave.serialize(), (short)0, (short)6);

        IPacket testPktLeaveIP = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:42")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("2001::1005:777").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdLeave))
                );
        s.packetInPacket(testPktLeaveIP.serialize(), (short)3, (short)6);
        System.out.println("send pkt-in-leave end");

         */
    }

    private static void sourceTest(PofSwitch s, byte eid17, byte eid18, byte eid19) {
        System.out.println("sourceTest");
        Scanner scanner = new Scanner(System.in);
        // String enter = scanner.nextLine();


        System.out.println("send pkt-in-join begin");
        byte[] scmpIdJoin = new byte[]{0x00, 0x00, 0x2c, 0x40,
                0x20, 0x06, 0x44, 0x00,
                0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x00, 0x66,
                0x01, 0x01, 0x00, 0x00,
                0x00, 0x01, 0x00, 0x01, 0x00,
                0x00, 0x02, 0x00, 0x10, 0x65, 0x66, 0x67, 0x68, 0x69, 0x43, 0x44, 0x45, 0x46, 0x47, 0x48, 0x61, 0x62, 0x63, 0x64, 0x65,
                0x00, 0x05, 0x00, 0x01, 0x00,
                0x00, 0x06, 0x00, 0x01, 0x01};
        scmpIdJoin[1] = (byte) scmpIdJoin.length;

        IPacket testPktJoin = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:44")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("2001::1005:777").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdJoin))
                );
        s.packetInPacket(testPktJoin.serialize(), (short) 3, (short) 6);
        System.out.println("send pkt-in-join end");
/*
        System.out.println("send pkt-in-join2 begin");
        byte[] scmpIdJoin2 = new byte[]{0x00, 0x00, 0x2c, 0x40,
                0x20, 0x06, 0x44, 0x00,
                0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x00, 0x66,
                0x01, 0x01, 0x00, 0x00,
                0x00, 0x01, 0x00, 0x01, 0x00,
                0x00, 0x02, 0x00, 0x10, 0x65, 0x66, 0x67, 0x68, 0x69, 0x43, 0x44, 0x45, 0x46, 0x47, 0x48, 0x61, 0x62, 0x63, 0x64, 0x65,
                0x00, 0x05, 0x00, 0x01, 0x00,
                0x00, 0x06, 0x00, 0x01, 0x01};
        scmpIdJoin2[1] = (byte) scmpIdJoin2.length;

        IPacket testPktJoin2 = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:44")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("2001::1005:222").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:380").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdJoin2))
                );
        s.packetInPacket(testPktJoin2.serialize(), (short) 3, (short) 6);
        System.out.println("send pkt-in-join2 end");


        System.out.println("send pkt-in-join3 begin");
        byte[] scmpIdJoin3 = new byte[]{0x00, 0x00, 0x2c, 0x40,
                0x20, 0x06, 0x44, 0x00,
                0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x00, 0x66,
                0x01, 0x01, 0x00, 0x00,
                0x00, 0x01, 0x00, 0x01, 0x00,
                0x00, 0x02, 0x00, 0x10, 0x65, 0x66, 0x67, 0x68, 0x69, 0x43, 0x44, 0x45, 0x46, 0x47, 0x48, 0x61, 0x62, 0x63, 0x64, 0x65,
                0x00, 0x05, 0x00, 0x01, 0x00,
                0x00, 0x06, 0x00, 0x01, 0x01};
        scmpIdJoin3[1] = (byte) scmpIdJoin3.length;

        IPacket testPktJoin3 = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:44")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("2001::1005:444").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:381").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdJoin3))
                );
        s.packetInPacket(testPktJoin3.serialize(), (short) 3, (short) 6);
        System.out.println("send pkt-in-join3 end");

 */

        System.out.println("send pkt-in-graft-ack begin");
        byte[] scmpIdGraftAck = new byte[]{0x00, 0x00, 0x2c, 0x40,
                0x20, 0x06, 0x44, 0x00,
                0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x00, 0x66,
                0x01, 0x04, 0x00, 0x00,
                0x00, 0x00, 0x00, 0x10, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x77,
                0x00, 0x02, 0x00, 0x10, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x77, 0x77,
                0x00, 0x06, 0x00, 0x01, 0x01};
        scmpIdGraftAck[1] = (byte) scmpIdGraftAck.length;

        IPacket testPktGraftAck = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:42")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("2001::1005:777").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdGraftAck))
                );
        s.packetInPacket(testPktGraftAck.serialize(), (short) 3, (short) 6);
        System.out.println("send pkt-in-graft-ack end");

        System.out.println("send pkt-in request-ack begin");
        byte[] scmpIdJoinAck = new byte[]{0x00, 0x00, 0x2c, 0x40,
                0x20, 0x06, 0x44, 0x00,
                0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x00, 0x66,
                0x01, 0x02, 0x00, 0x00};
        scmpIdJoinAck[1] = (byte) scmpIdJoinAck.length;

        IPacket testJoinAck = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:42")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("::").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdJoinAck))
                );
        s.packetInPacket(testJoinAck.serialize(), (short) 1, (short) 6);
        System.out.println("send pkt-in request-ack end");
/*

        enter = scanner.nextLine();
        System.out.println("send pkt-in-join2 start");
        IPacket testPktJoin2 = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:44")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("2001::1005:111").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdJoin))
                );
        s.packetInPacket(testPktJoin2.serialize(), (short) 2, (short) 6);
        System.out.println("send pkt-in-join2 end");


        enter = scanner.nextLine();
        System.out.println("send pkt-in-graft-ack2 start");
        IPacket testPktGraftAck2 = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:42")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("2001::1005:111").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdGraftAck))
                );
        s.packetInPacket(testPktGraftAck2.serialize(), (short)2, (short)6);
        System.out.println("send pkt-in-graft-ack2 end");



        enter = scanner.nextLine();
        System.out.println("send pkt-in-leave2 begin");
        byte[] scmpIdLeave2 = new byte[]{0x00, 0x00, 0x2c, 0x40,
                0x20, 0x06, 0x44, 0x00,
                0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x00, 0x66,
                0x01, 0x05, 0x00, 0x00,
                0x00, 0x01, 0x00, 0x01, 0x00};
        scmpIdLeave2[1] = (byte) scmpIdLeave2.length;
        IPacket testPktleave2 = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:44")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("2001::1005:111").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdLeave2))
                );
        s.packetInPacket(testPktleave2.serialize(), (short) 2, (short) 6);
        System.out.println("send pkt-in-leave2 end");


        otherMsgs(s,eidlast);



        //enter = scanner.nextLine();
        System.out.println("send pkt-in request-ack begin");
        byte[] scmpIdJoinAck = new byte[]{0x00, 0x00, 0x2c, 0x40,
                0x20, 0x06, 0x44, 0x00,
                0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x00, 0x66,
                0x01, 0x02, 0x00, 0x00};
        scmpIdJoinAck[1] = (byte) scmpIdJoinAck.length;

        IPacket testJoinAck = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:42")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("::").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdJoinAck))
                );
        s.packetInPacket(testJoinAck.serialize(), (short) 1, (short) 6);
        System.out.println("send pkt-in request-ack end");
        */


        // enter = scanner.nextLine();
        System.out.println("send pkt-in-leave begin");
        byte[] scmpIdLeave = new byte[]{0x00, 0x00, 0x2c, 0x40,
                0x20, 0x06, 0x44, 0x00,
                0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x00, 0x66,
                0x01, 0x05, 0x00, 0x00,
                0x00, 0x01, 0x00, 0x01, 0x00};
        scmpIdLeave[1] = (byte) scmpIdLeave.length;

        IPacket testPktLeaveIP = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:42")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("2001::1005:777").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdLeave))
                );
        s.packetInPacket(testPktLeaveIP.serialize(), (short)3, (short)6);
        System.out.println("send pkt-in-leave end");

/*

        System.out.println("send pkt-in-leave2 start");
        IPacket testPktleave2 = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:44")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("2001::1005:111").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdLeave))
                );
        s.packetInPacket(testPktleave2.serialize(), (short) 2, (short) 6);
        System.out.println("send pkt-in-leave2 end");



        //enter = scanner.nextLine();
        System.out.println("send pkt-in leave-ack begin");
        byte[] scmpIdLeaveAck = new byte[]{0x00, 0x00, 0x2c, 0x40,
                0x20, 0x06, 0x44, 0x00,
                0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x00, 0x66,
                0x01, 0x06, 0x00, 0x00};
        scmpIdLeaveAck[1] = (byte) scmpIdLeaveAck.length;

        IPacket testLeaveAck = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:42")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("::").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdLeaveAck))
                );
        s.packetInPacket(testLeaveAck.serialize(), (short) 1, (short) 6);
        System.out.println("send pkt-in leave-ack end");
 */


        /*
                enter = scanner.nextLine();
        System.out.println("send pkt-in-join2 start");
        IPacket testPktJoin2 = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:44")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("2001::1005:111").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdJoin))
                );
        s.packetInPacket(testPktJoin2.serialize(), (short) 2, (short) 6);
        System.out.println("send pkt-in-join2 end");
        System.out.println("send pkt-in-graft-ack2 start");
        IPacket testPktGraftAck2 = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:42")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("2001::1005:111").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdGraftAck))
                );
        s.packetInPacket(testPktGraftAck2.serialize(), (short)3, (short)6);
        System.out.println("send pkt-in-graft-ack2 end");

         */
    }

    private static void littleNodeMiddleLoadTest(PofSwitch s, byte eid17, byte eid18, byte eid19) {
        System.out.println("littleNodeMiddleLoadTest");
        Scanner scanner = new Scanner(System.in);
        String enter = scanner.nextLine();

        System.out.println("send pkt-in-join2-indirect begin");
        byte[] scmpIdJoin2 = new byte[]{0x00, 0x00, 0x2c, 0x40,
                0x20, 0x06, 0x44, 0x00,
                0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x00, 0x66,
                0x01, 0x01, 0x00, 0x00,
                0x00, 0x01, 0x00, 0x01, 0x00,
                0x00, 0x02, 0x00, 0x10, 0x65, 0x66, 0x67, 0x68, 0x69, 0x43, 0x44, 0x45, 0x46, 0x47, 0x48, 0x61, 0x62, 0x63, 0x64, 0x65,
                0x00, 0x05, 0x00, 0x01, 0x01,
                0x00, 0x06, 0x00, 0x01, 0x01};
        scmpIdJoin2[1] = (byte) scmpIdJoin2.length;

        IPacket testPktJoin2 = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:44")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("2001::1005:777").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdJoin2))
                );
        s.packetInPacket(testPktJoin2.serialize(), (short) 3, (short) 6);
        System.out.println("send pkt-in-join2-indirect end");

        System.out.println("send pkt-in-graft-ack begin");
        byte[] scmpIdGraftAck = new byte[]{0x00, 0x00, 0x2c, 0x40,
                0x20, 0x06, 0x44, 0x00,
                0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x00, 0x66,
                0x01, 0x04, 0x00, 0x00,
                0x00, 0x00, 0x00, 0x10, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x77,
                0x00, 0x02, 0x00, 0x10, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x77, 0x77,
                0x00, 0x06, 0x00, 0x01, 0x01};
        scmpIdGraftAck[1] = (byte) scmpIdGraftAck.length;

        IPacket testPktGraftAck = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:42")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("2001::1005:777").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdGraftAck))
                );
        s.packetInPacket(testPktGraftAck.serialize(), (short)3, (short)6);
        System.out.println("send pkt-in-graft-ack end");

    }

    private static  void littleNodeTest(PofSwitch s,byte eid17,byte eid18,byte eid19) {
        System.out.println("littleNodeTest");
        Scanner scanner = new Scanner(System.in);
        String enter = scanner.nextLine();

        System.out.println("send pkt-in-join-indirect begin");
        byte[] scmpIdJoin = new byte[]{0x00, 0x00, 0x2c, 0x40,
                0x20, 0x06, 0x44, 0x00,
                0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x01, 0x11,
                0x01, 0x01, 0x00, 0x00,
                0x00, 0x01, 0x00, 0x01, 0x00,
                0x00, 0x02, 0x00, 0x10, 0x65, 0x66, 0x67, 0x68, 0x69, 0x43, 0x44, 0x45, 0x46, 0x47, 0x48, 0x61, 0x62, 0x63, 0x64, 0x65,
                0x00, 0x05, 0x00, 0x01, 0x01,
                0x00, 0x06, 0x00, 0x01, 0x01};
        scmpIdJoin[1] = (byte) scmpIdJoin.length;

        IPacket testPktJoin = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:44")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("2001::1005:333").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdJoin))
                );
        s.packetInPacket(testPktJoin.serialize(), (short) 3, (short) 6);
        System.out.println("send pkt-in-join-indirect end");


        System.out.println("send pkt-in Graft-Ok begin");
        byte[] scmpIdGraftOk = new byte[]{0x00, 0x00, 0x2c, 0x40,
                0x20, 0x06, 0x44, 0x00,
                0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x01, 0x11,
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
                        .setSourceAddress(Ip6Address.valueOf("2001::1005:111").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdGraftOk))
                );
        s.packetInPacket(testPktGOK.serialize(), (short) 2, (short) 6);
        System.out.println("send pkt-in Graft-Ok end");

        enter = scanner.nextLine();
        System.out.println("send pkt-in-graft-ack begin");
        byte[] scmpIdGraftAck = new byte[]{0x00, 0x00, 0x2c, 0x40,
                0x20, 0x06, 0x44, 0x00,
                0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x00, 0x66,
                0x01, 0x04, 0x00, 0x00,
                0x00, 0x00, 0x00, 0x10, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x77,
                0x00, 0x02, 0x00, 0x10, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x77, 0x77,
                0x00, 0x06, 0x00, 0x01, 0x01};
        scmpIdGraftAck[1] = (byte) scmpIdGraftAck.length;

        IPacket testPktGraftAck = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:42")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("2001::1005:333").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdGraftAck))
                );
        s.packetInPacket(testPktGraftAck.serialize(), (short)3, (short)6);
        System.out.println("send pkt-in-graft-ack end");

/*
        System.out.println("<success,success>  test other msgs begin");

        enter = scanner.nextLine();
        downstreamMsgs(s,eidlast);
        enter = scanner.nextLine();
        upstreamMsgs(s,eidlast);

        System.out.println("<success,success>  test other msgs end");


        System.out.println("<success,null>  new join ");
        enter = scanner.nextLine();
        System.out.println("send pkt-in-join2-direct begin");
        byte[] scmpIdJoin2 = new byte[]{0x00, 0x00, 0x2c, 0x40,
                0x20, 0x06, 0x44, 0x00,
                0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x00, 0x66,
                0x01, 0x01, 0x00, 0x00,
                0x00, 0x01, 0x00, 0x01, 0x00,
                0x00, 0x02, 0x00, 0x10, 0x65, 0x66, 0x67, 0x68, 0x69, 0x43, 0x44, 0x45, 0x46, 0x47, 0x48, 0x61, 0x62, 0x63, 0x64, 0x65,
                0x00, 0x05, 0x00, 0x01, 0x00,
                0x00, 0x06, 0x00, 0x01, 0x01};
        scmpIdJoin2[1] = (byte) scmpIdJoin2.length;

        IPacket testPktJoin2 = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:44")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("2001::1005:333").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdJoin2))
                );
        s.packetInPacket(testPktJoin2.serialize(), (short) 3, (short) 6);
        System.out.println("send pkt-in-join2-direct end");

        System.out.println("<success,send-graft-ok>  test graft-fail begin");
        System.out.println("send pkt-in Graft-FAIL begin");
        byte[] scmpIdGraftFail = new byte[]{0x00, 0x00, 0x2c, 0x40,
                0x20, 0x06, 0x44, 0x00,
                0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x00, 0x66,
                0x01, 0x03, 0x00, 0x00,
                0x00, 0x01, 0x00, 0x01, 0x00,
                0x00, 0x03, 0x00, 0x01, 0x02,
                0x00, 0x04, 0x00, 0x01, 0x02};
        scmpIdGraftFail[1] = (byte) scmpIdGraftFail.length;

        IPacket testPktGFAIL = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:42")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("2001::1005:111").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdGraftFail))
                );
        s.packetInPacket(testPktGFAIL.serialize(), (short)2, (short)6);
        System.out.println("send pkt-in Graft-FAIL end");

        System.out.println("<success,send-graft-ok>  test graft-fail begin");
 */
        /*
        System.out.println("<success,send-graft-ok>  test other msgs begin");

        enter = scanner.nextLine();
        downstreamMsgs(s,eidlast);
        enter = scanner.nextLine();
        upstreamMsgs(s,eidlast);

        System.out.println("<success,send-graft-ok>  test other msgs end");


        System.out.println("<success,send-graft-ok> -> <success,success> test");
        enter = scanner.nextLine();
        System.out.println("send pkt-in-graft-ack2 begin");
        IPacket testPktGraftAck2 = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:42")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("2001::1005:333").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdGraftAck))
                );
        s.packetInPacket(testPktGraftAck2.serialize(), (short)3, (short)6);
        System.out.println("send pkt-in-graft-ack2 end");
        System.out.println("<success,success>  test other msgs end");

         */
        /*
        System.out.println("<success,success>  test leave1 begin");
        enter = scanner.nextLine();
        System.out.println("send pkt-in-leave begin");
        byte[] scmpIdLeave = new byte[]{0x00, 0x00, 0x2c, 0x40,
                0x20, 0x06, 0x44, 0x00,
                0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x00, 0x66,
                0x01, 0x05, 0x00, 0x00,
                0x00, 0x01, 0x00, 0x01, 0x00};
        scmpIdLeave[1] = (byte) scmpIdLeave.length;

        IPacket testPktLeave = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:42")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("2001::1005:777").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdLeave))
                );
        s.packetInPacket(testPktLeave.serialize(), (short)3, (short)6);
        System.out.println("<success,success>  test leave1 end");

         */
        /*
        enter = scanner.nextLine();
        System.out.println("<success,success>  test leave2 begin");
        IPacket testPktLeave2 = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:42")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("2001::1005:333").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdLeave))
                );
        s.packetInPacket(testPktLeave2.serialize(), (short)3, (short)6);
        System.out.println("<success,success>  test leave2 end");

         */
    }

    private static  void leave1(PofSwitch s,byte eid17,byte eid18,byte eid19) {
        System.out.println("leave1");
        Scanner scanner = new Scanner(System.in);
        System.out.println("<success,success>  test leave1 begin");

        String enter = scanner.nextLine();
        System.out.println("send pkt-in-leave begin");
        byte[] scmpIdLeave = new byte[]{0x00, 0x00, 0x2c, 0x40,
                0x20, 0x06, 0x44, 0x00,
                0x02, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x70, 0x70, 0x70, 0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, eid17, eid18, eid19,
                // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                0x20, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x10, 0x05, 0x00, 0x66,
                0x01, 0x05, 0x00, 0x00,
                0x00, 0x01, 0x00, 0x01, 0x00};
        scmpIdLeave[1] = (byte) scmpIdLeave.length;

        IPacket testPktLeave = new Ethernet()
                .setDestinationMACAddress("70:f9:6d:59:47:42")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("2001::1005:333").toOctets())
                        .setDestinationAddress(Ip6Address.valueOf("2001::1005:66").toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(scmpIdLeave))
                );
        s.packetInPacket(testPktLeave.serialize(), (short)3, (short)6);
        System.out.println("<success,success>  test leave1 end");
    }

    public static void main(String args[]) {
        Scanner scanner = new Scanner(System.in);
        System.out.print("请输入测试的eid个数: ");
        int testeidnum = scanner.nextInt();
        System.out.println("输入测试的eid个数: " + testeidnum);
        System.out.print("请输入测试的次数: ");
        int testnum = scanner.nextInt();
        System.out.println("输入测试的次数: " + testnum);
        scanner.close();

        ClientBootstrap bootstrap = null;
        try {
            PofPerfConfig config = new PofPerfConfig();
            config.setIp("192.168.150.210");

            bootstrap = new ClientBootstrap(new NioClientSocketChannelFactory(Executors.newCachedThreadPool(), Executors.newCachedThreadPool(), config.getThreads()));
            bootstrap.setPipelineFactory(new ChannelPipelineFactory() {
                @Override
                public ChannelPipeline getPipeline() throws Exception {
                    return Channels.pipeline(new PofMessageDecoder(), new PofMessageEncoder(), new PofChannelHandler());
                }
            });

            // Start the connection attempt.
            PofSwitch s = new PofSwitchSimulator(bootstrap, config);

            s.start();

            Thread.sleep(2000);
            for(int i=0;i<testnum;i++) {
                System.out.println("------testnum:"+i);
                byte[] eid = new byte[3];
                for(int j=1;j<=testeidnum;j++) {
                    eid[2] = (byte)(j & 0xff);
                    eid[1] = (byte)((j >> 8) & 0xff);
                    eid[0] = (byte)((j >> 16) & 0xff);
                    System.out.println("**********send request eid:"+String.format("%02X ", eid[0])+"+"+String.format("%02X ", eid[1])+"+"+String.format("%02X ", eid[2]));

                    //littleNodeTest(s, eid[0],eid[1],eid[2]);
                    //littleNodeMiddleLoadTest(s, eid[0],eid[1],eid[2]);
                    //littleNodeMiddleLoadTest(s, eid[0],eid[1],eid[2]);
                    //sourceTest(s, eid[0],eid[1],eid[2]);

                    edgeTest(s, eid[0],eid[1],eid[2]);
                    Thread.sleep(1000);
                    joinAck(s, eid[0],eid[1],eid[2]);
                    graftOk(s, eid[0],eid[1],eid[2]);
                    gatewayAck(s, (byte) 0x04, eid[0],eid[1],eid[2]);
                    Thread.sleep(1000);


                    //graftFailed(s, eid[0],eid[1],eid[2]);
                    //gatewayAck(s, (byte) 0x05, eid[0],eid[1],eid[2]);

                    /*
                    for(int k=1;k<1000;k++) {
                        //heartbeat
                        heartBeat(s, eid[0], eid[1], eid[2]);
                        //gatewayAck(s, (byte)0x07, eid[0], eid[1], eid[2]);
                        Thread.sleep(1000);
                    }

                     */
                }
                //leave
/*
                for(int j=1;j<=testeidnum;j++) {
                    eid[2] = (byte)(j & 0xff);
                    eid[1] = (byte)((j >> 8) & 0xff);
                    eid[0] = (byte)((j >> 16) & 0xff);
                    System.out.println("**********send leave eid:"+String.format("%02X ", eid[0])+"+"+String.format("%02X ", eid[1])+"+"+String.format("%02X ", eid[2]));

                    gatewayAck(s, (byte) 0x05, eid[0],eid[1],eid[2]);

                }

 */


                Thread.sleep(3000);

            }

            Thread.sleep(1000L * 60);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
