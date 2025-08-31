package nnnmc.seanet.controller.pofperf.testcases.multicast;

import nnnmc.seanet.controller.pofperf.PofPerfConfig;
import nnnmc.seanet.controller.pofperf.PofSwitchPort;
import nnnmc.seanet.controller.pofperf.PofSwitchSimulator;
import nnnmc.seanet.controller.pofperf.PofSwitchState;
import org.jboss.netty.bootstrap.ClientBootstrap;
import org.onlab.packet.*;
import org.onosproject.floodlightpof.protocol.*;
import org.onosproject.floodlightpof.protocol.instruction.OFInstruction;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionType;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public class PofSwitchSimulator4Multicast extends PofSwitchSimulator {
    public static Map<Ip6Address, PofSwitchSimulator> pofswitchMap = new HashMap<>();
    public Ip6Address ip6Address = null;
    private static AtomicInteger sendNum = new AtomicInteger(0);
    ;

    private float packetLossRate = 0;
    private long egressLoad = 0;

    public void setIp6Address(Ip6Address ip6Address) {
        this.ip6Address = ip6Address;
        pofswitchMap.put(ip6Address, this);
    }

    public Ip6Address getIp6Address() {
        return this.ip6Address;
    }

    //    public void addPofswitchMapItem(Ip6Address ip6Address,  PofSwitchSimulator pofSwitchSimulator) {
//        pofswitchMap.put(ip6Address, pofSwitchSimulator);
//    }

    @Override
    public void packetReceived(PofSwitchPort port, byte[] pkt) {
        if (pkt == null) {
            return;
        }
        if (getState() == PofSwitchState.ACTIVE) {
            List<OFMessage> msglist = new ArrayList<OFMessage>();
            OFPacketIn packetIn = new OFPacketIn();
            packetIn.setBufferId(0xffffffff);
            packetIn.setTotalLength((short) pkt.length);
            packetIn.setReason(OFPacketIn.OFPacketInReason.OFPR_NO_MATCH);
            packetIn.setTableId((byte) 6);
            packetIn.setCookie(System.nanoTime());
            packetIn.setDeviceId(this.getId());
            packetIn.setSlotId((short) 0);
            packetIn.setPortId((short) port.getId());
            packetIn.setPacketData(pkt);

            msglist.add(packetIn);
            writeMsg(msglist);
        }
    }

    public PofSwitchSimulator4Multicast(ClientBootstrap bootstrap, PofPerfConfig config){
        super(bootstrap, config);
    }

    private void sendBandwidthQueryACK(boolean reSend,PofSwitchSimulator pofSwitchSimulator,Ip6Address srcIp6Address,Ip6Address dstIp6Address,byte[] idpData){
        // System.out.println("bandwidth query srcip:"+srcIp6Address.toString()+" dstip:"+dstIp6Address.toString()+" deviceid:"
        //         +pofSwitchSimulator.getId()+" sendnum:"+sendNum.get());
        if (sendNum.incrementAndGet() > 300) {
            sendNum.set(0);
        }

        if (!reSend && sendNum.incrementAndGet() > 5) {
            return;
        }
        // send bandwidth query ack
        byte[] bandwidthAckBytes1 = new byte[]{0x00, 0x00, 0x2c, 0x40,
                0x20, 0x06, 0x44, 0x00,
                idpData[8], idpData[9], idpData[10], idpData[11], idpData[12], idpData[13], idpData[14], idpData[15], (byte) idpData[16], (byte) idpData[17], idpData[18], idpData[19], idpData[20], idpData[21], idpData[22], idpData[23], idpData[24], (byte) idpData[25], (byte) idpData[26], (byte) idpData[27],
                //0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00
            };


        byte[] bandwidthAckBytes2 = new byte[]{0x01, 0x0b, 0x00, 0x00, 0x00, 0x06, 0x00, 0x01, 0x01, 0x00, 0x11, 0x00, 0x10};

        double upBandwidthLoadRate = 0.17;
        double downBandwidthLoadRate = 0.28;
        byte[] upBandwidthLoadRateBytes = ByteBuffer.allocate(Long.BYTES).putDouble(upBandwidthLoadRate).array();
        byte[] downBandwidthLoadRateBytes = ByteBuffer.allocate(Long.BYTES).putDouble(downBandwidthLoadRate).array();

        byte[] bandwidthAckBytes = mergeByteArrays(bandwidthAckBytes1,dstIp6Address.toOctets(),bandwidthAckBytes2,upBandwidthLoadRateBytes,downBandwidthLoadRateBytes);


        bandwidthAckBytes[2] = (byte) bandwidthAckBytes.length;
        IPacket bandwidthAckPkt = new Ethernet()
                .setDestinationMACAddress("A4:23:05:03:03:01")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(dstIp6Address.toOctets())
                        .setDestinationAddress(srcIp6Address.toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(bandwidthAckBytes))
                );
        pofSwitchSimulator.packetInPacket(bandwidthAckPkt.serialize(), (short) 2, (short) 0);
    }

    private static byte[] mergeByteArrays(byte[]... arrays) {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();

        try {
            for (byte[] array : arrays) {
                outputStream.write(array);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }

        return outputStream.toByteArray();
    }

    @Override
    public void notifyPacketOut(OFPacketOut packetOut) {
        List<OFInstruction> insList = packetOut.getInstructionList();
        for (int i = 0; i < insList.size(); i++) {
            OFInstruction ins = insList.get(i);
            if (!OFInstructionType.OUTPUT.equals(ins.getType()) && !OFInstructionType.GOTO_DIRECT_TABLE.equals(ins.getType())
                    && !OFInstructionType.GOTO_TABLE.equals(ins.getType())) {
                continue;
            }

            //                OFInstructionOutput insOutput=(OFInstructionOutput)ins;
            //                if(insOutput.getPortId() == FLOOD_PORT_ID) {
            //                    for(int j = 0; j < PORT_NUM; j++) {
            //                        sendPacket(getPort(j), packetOut.getPacketData());
            //                    }
            //                } else {
            //                    sendPacket(getPort(insOutput.getPortId()),packetOut.getPacketData());
            //                }

            byte[] etherBytes = packetOut.getPacketData();
            try {
                Ethernet ethernet = Ethernet.deserializer().deserialize(etherBytes, 0, etherBytes.length);
                if (ethernet.getEtherType() == Ethernet.TYPE_IPV6) {
                    IPv6 ipv6 = (IPv6) ethernet.getPayload();
                    Ip6Address dstIp6Address = IpAddress.valueOf(IpAddress.Version.INET6, ipv6.getDestinationAddress()).getIp6Address();
                    Ip6Address srcIp6Address = IpAddress.valueOf(IpAddress.Version.INET6, ipv6.getSourceAddress()).getIp6Address();

                    PofSwitchSimulator pofSwitchSimulator = pofswitchMap.get(dstIp6Address);
                    if (pofSwitchSimulator == null) {
                        // System.out.println("dstip:" + Ip6Address.valueOf(((IPv6)ipv6).getDestinationAddress()).toString());
                        pofSwitchSimulator = pofswitchMap.get(IpAddress.valueOf(IpAddress.Version.INET6, ipv6.getSourceAddress()).getIp6Address());

                    }
                    if (pofSwitchSimulator == null) {
                        return;
                    }

                    if (pofSwitchSimulator.getId() == this.getId()) {
                        ////System.out.println("The destination address for this message is the receiving switch itself, and is ignored at this stage.");
                        if (dstIp6Address.equals(Ip6Address.valueOf("2001:3::1"))) {

                            // idp
                            byte[] idpData = ipv6.getPayload().serialize();
                            ////System.out.println("send req-ack to up node:"+(byte) idpData[29]+ (byte) idpData[30]+ (byte) idpData[31]);
                            /*
                            if (idpData.length < 72) {
                                //System.out.println("idpData length invalid:" + idpData.length + " need min length 72");
                                return;
                            }

                             */
                            if (idpData[0] != 0x00) {
                                // System.out.println("idpData nextHeader invalid:" + idpData[0]);
                                return;
                            }
                            if (idpData[44] != 0x01) {
                                // System.out.println("scmp nextHeader invalid:" + idpData[45]);
                                return;
                            }
                            byte ackFlag = 0x02;
                            if (idpData[45] == 0x01) {
                                // request
                                ackFlag = 0x02;
                            } else if (idpData[45] == 0x05) {
                                // prune
                                ackFlag = 0x06;
                            } else {
                                // System.out.println("scmp invalid:" + idpData[45] + " ignore, sourcePE");
                                return;
                            }
                            // send req-ack to up node
                            byte[] requestAckBytes = new byte[]{0x00, 0x00, 0x2c, 0x40,
                                    0x20, 0x06, 0x44, 0x00,
                                    idpData[8], idpData[9], idpData[10], idpData[11], idpData[12], idpData[13], idpData[14], idpData[15], (byte) idpData[16], (byte) idpData[17], idpData[18], idpData[19], idpData[20], idpData[21], idpData[22], idpData[23], idpData[24], (byte) idpData[25], (byte) idpData[26], (byte) idpData[27],
                                    // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                                    0x20, 0x01, 0x00, 0x03, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x01,
                                    0x01, ackFlag, 0x00, 0x00};
                            IPacket requestAckPkt = new Ethernet()
                                    .setDestinationMACAddress("A4:23:05:03:03:01")
                                    .setSourceMACAddress("20:0d:b0:ca:29:7d")
                                    .setEtherType(Ethernet.TYPE_IPV6)
                                    .setPayload(new IPv6()
                                            .setSourceAddress(Ip6Address.valueOf("::").toOctets())
                                            .setDestinationAddress(Ip6Address.valueOf("2001:3::1").toOctets())
                                            .setNextHeader((byte) 0x92)
                                            .setPayload(new Data(requestAckBytes))
                                    );
                            pofSwitchSimulator.packetInPacket(requestAckPkt.serialize(), (short) 1, (short) 45);


                        } else if (dstIp6Address.equals(Ip6Address.valueOf("2001:1::1"))) {
                            // gateway graft ack
                            byte[] idpData = ipv6.getPayload().serialize();
                            /*
                            if (idpData.length < 72) {
                                // System.out.println("idpData length invalid:" + idpData.length + " need min length 72");
                                return;
                            }

                             */
                            if (idpData[0] != 0x00) {
                                // System.out.println("idpData nextHeader invalid:" + idpData[0]);
                                return;
                            }
                            if (idpData[44] != 0x01) {
                                // System.out.println("scmp nextHeader invalid:" + idpData[45]);
                                return;
                            }
                            byte ackFlag = 0x04;
                            if (idpData[45] == 0x03) {
                                // graft
                                ackFlag = 0x04;
                            } else if (idpData[45] == 0x0a) {
                                // bandwidth query
                                sendBandwidthQueryACK(true, pofSwitchSimulator, srcIp6Address, dstIp6Address, idpData);
                                return;
                            } else {
                                // System.out.println("scmp invalid:" + idpData[45] + " ignore, edge");
                                return;
                            }
                            // System.out.println("send graft-ack to edge node\"2001:1::1\":"+(byte) idpData[29]+ (byte) idpData[30]+ (byte) idpData[31]);
                            // send graft ack
                            byte[] graftAckBytes = new byte[]{0x00, 0x00, 0x2c, 0x40,
                                    0x20, 0x06, 0x44, 0x00,
                                    idpData[8], idpData[9], idpData[10], idpData[11], idpData[12], idpData[13], idpData[14], idpData[15], (byte) idpData[16], (byte) idpData[17], idpData[18], idpData[19], idpData[20], idpData[21], idpData[22], idpData[23], idpData[24], (byte) idpData[25], (byte) idpData[26], (byte) idpData[27],
                                    // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                                    0x20, 0x01, 0x00, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x01,
                                    0x01, ackFlag, 0x00, 0x00};
                            IPacket graftAckPkt = new Ethernet()
                                    .setDestinationMACAddress("A4:23:05:03:03:01")
                                    .setSourceMACAddress("20:0d:b0:ca:29:7d")
                                    .setEtherType(Ethernet.TYPE_IPV6)
                                    .setPayload(new IPv6()
                                            .setSourceAddress(Ip6Address.valueOf("::").toOctets())
                                            .setDestinationAddress(Ip6Address.valueOf("2001:1::1").toOctets())
                                            .setNextHeader((byte) 0x92)
                                            .setPayload(new Data(graftAckBytes))
                                    );
                            pofSwitchSimulator.packetInPacket(graftAckPkt.serialize(), (short) 1, (short) 45);
                        } else if (dstIp6Address.equals(Ip6Address.valueOf("2001:11::1"))) {
                            // gateway graft ack
                            byte[] idpData = ipv6.getPayload().serialize();
                            /*
                            if (idpData.length < 72) {
                                //System.out.println("idpData length invalid:" + idpData.length + " need min length 72");
                                return;
                            }

                             */
                            if (idpData[0] != 0x00) {
                                // System.out.println("idpData nextHeader invalid:" + idpData[0]);
                                return;
                            }
                            if (idpData[44] != 0x01) {
                                // System.out.println("scmp nextHeader invalid:" + idpData[45]);
                                return;
                            }
                            byte ackFlag = 0x04;
                            if (idpData[45] == 0x03) {
                                // graft
                                ackFlag = 0x04;
                            } else {
                                // System.out.println("scmp invalid:" + idpData[45] + " ignore, edge");
                                return;
                            }
                            // System.out.println("send graft-ack to edge node:"+(byte) idpData[29]+ (byte) idpData[30]+ (byte) idpData[31]);
                            // send graft ack
                            byte[] graftAckBytes = new byte[]{0x00, 0x00, 0x2c, 0x40,
                                    0x20, 0x06, 0x44, 0x00,
                                    idpData[8], idpData[9], idpData[10], idpData[11], idpData[12], idpData[13], idpData[14], idpData[15], (byte) idpData[16], (byte) idpData[17], idpData[18], idpData[19], idpData[20], idpData[21], idpData[22], idpData[23], idpData[24], (byte) idpData[25], (byte) idpData[26], (byte) idpData[27],
                                    // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                                    0x20, 0x01, 0x00, 0x11, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x01,
                                    0x01, ackFlag, 0x00, 0x00};
                            IPacket graftAckPkt = new Ethernet()
                                    .setDestinationMACAddress("A4:23:05:03:03:01")
                                    .setSourceMACAddress("20:0d:b0:ca:29:7d")
                                    .setEtherType(Ethernet.TYPE_IPV6)
                                    .setPayload(new IPv6()
                                            .setSourceAddress(Ip6Address.valueOf("::").toOctets())
                                            .setDestinationAddress(Ip6Address.valueOf("2001:11::1").toOctets())
                                            .setNextHeader((byte) 0x92)
                                            .setPayload(new Data(graftAckBytes))
                                    );
                            pofSwitchSimulator.packetInPacket(graftAckPkt.serialize(), (short) 1, (short) 45);
                        } else {// if(dstIp6Address.equals(Ip6Address.valueOf("2001:11::1"))) {
                            // gateway graft ack
                            byte[] idpData = ipv6.getPayload().serialize();
                            // System.out.println("idpdata:"+idpData);
                            /*
                            if (idpData.length < 72) {
                                // System.out.println("idpData length invalid:" + idpData.length + " need min length 72");
                                return;
                            }

                             */
                            if (idpData[0] != 0x00) {
                                System.out.println("idpData nextHeader invalid:" + idpData[0] + "dstip:" + dstIp6Address.toString());
                                return;
                            }
                            if (idpData[44] != 0x01) {
                                System.out.println("scmp nextHeader invalid:" + idpData[44] + "dstip:" + dstIp6Address.toString());
                                return;
                            }
                            byte ackFlag = 0x04;
                            if (idpData[45] == 0x03) {
                                // graft
                                // System.out.println("dstip:"+dstIp6Address.toString()+"send graft-ack to edge node:"+(byte) idpData[29]+ (byte) idpData[30]+ (byte) idpData[31]);
                                ackFlag = 0x04;
                            } else if (idpData[45] == 0x0a) {
                                // bandwidth query
                                sendBandwidthQueryACK(true, pofSwitchSimulator, srcIp6Address, dstIp6Address, idpData);

                                return;
                            } else {
                                // System.out.println("scmp invalid:" + idpData[45] + " ignore, edge");
                                return;
                            }
                            // System.out.println("send graft-ack to edge node:"+(byte) idpData[29]+ (byte) idpData[30]+ (byte) idpData[31]);
                            // send graft ack
                            byte[] graftAckBytes1 = new byte[]{0x00, 0x00, 0x2c, 0x40,
                                    0x20, 0x06, 0x44, 0x00,
                                    idpData[8], idpData[9], idpData[10], idpData[11], idpData[12], idpData[13], idpData[14], idpData[15], (byte) idpData[16], (byte) idpData[17], idpData[18], idpData[19], idpData[20], idpData[21], idpData[22], idpData[23], idpData[24], (byte) idpData[25], (byte) idpData[26], (byte) idpData[27],
                                    // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00
                            };


                            // 0x20, 0x01, 0x00, 0x11, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x11,
                            byte[] graftAckBytes2 = new byte[]{0x01, ackFlag, 0x00, 0x00};


                            byte[] graftAckBytes = mergeByteArrays(graftAckBytes1, dstIp6Address.toOctets(), graftAckBytes2);


                            graftAckBytes[2] = (byte) graftAckBytes.length;
                            IPacket graftAckPkt = new Ethernet()
                                    .setDestinationMACAddress("A4:23:05:03:03:01")
                                    .setSourceMACAddress("20:0d:b0:ca:29:7d")
                                    .setEtherType(Ethernet.TYPE_IPV6)
                                    .setPayload(new IPv6()
                                            .setSourceAddress(Ip6Address.valueOf("::").toOctets())
                                            .setDestinationAddress(dstIp6Address.toOctets())
                                            .setNextHeader((byte) 0x92)
                                            .setPayload(new Data(graftAckBytes))
                                    );
                            pofSwitchSimulator.packetInPacket(graftAckPkt.serialize(), (short) 1, (short) 45);
                        }
                    } else {
                        // System.out.println("switch:" + this.getId() + " get pkt-out message, this message pkt-in to controller by switch:" + pofSwitchSimulator.getId());

                        byte[] idpData = ipv6.getPayload().serialize();

                        // System.out.println("idpData[45]:"+idpData[45]+";idp45:"+idpData[45]+";idp44:"+idpData[44]);
                        if (idpData[45] == 0x0a) {
                            // bandwidth query
                            sendBandwidthQueryACK(true, pofSwitchSimulator, srcIp6Address, dstIp6Address, idpData);
                            return;
                        }
                        // ipv6.setSourceAddress(this.ip6Address.toOctets());
                        pofSwitchSimulator.packetInPacket(ethernet.serialize(), (short) 2, (short) 0);
                    }
                }
            } catch (Exception e) {
                // System.out.println(e);
                e.printStackTrace();
            }

        }
    }

    @Override
    public void setLitterNodeIp(){
        Ip6Address ip6Address = null;
        switch (this.getId()){
            case 2:
                ip6Address = Ip6Address.valueOf("2001::1005:666");
                break;
            case 0x21:
                ip6Address = Ip6Address.valueOf("2001::1005:661");
                break;
            case 0x22:
                ip6Address = Ip6Address.valueOf("2001::1005:662");
                break;
            case 0x23:
                ip6Address = Ip6Address.valueOf("2001::1005:663");
                break;
            case 0x24:
                ip6Address = Ip6Address.valueOf("2001::1005:664");
                break;
            default:
                break;
        }
        if(ip6Address!=null){
            List<OFMessage> msglist = new ArrayList<OFMessage>();
            OFPortIpUpdate ipUpdate = new OFPortIpUpdate();
            ipUpdate.setIpAddress(ip6Address);
            ipUpdate.setSlotId((short) 0xffff);
            ipUpdate.setPortId((short) 0);
            msglist.add(ipUpdate);
            writeMsg(msglist);
        }
        return;
    }


    @Override
    public long getEgressLoad(int portId) {
        return egressLoad;
    }

    public void setEgressLoad(long egressLoad) {
        this.egressLoad = egressLoad;
    }

    @Override
    public float getPacketLossRate() {
        return this.packetLossRate;
    }

    public void setPacketLossRate(float packetLossRate) {
        this.packetLossRate = packetLossRate;
    }
}
