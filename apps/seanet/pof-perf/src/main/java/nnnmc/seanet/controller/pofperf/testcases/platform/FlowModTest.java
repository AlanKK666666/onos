package nnnmc.seanet.controller.pofperf.testcases.platform;

import nnnmc.seanet.controller.pofperf.Host;
import nnnmc.seanet.controller.pofperf.PofChannel;
import nnnmc.seanet.controller.pofperf.PofChannelHandler;
import nnnmc.seanet.controller.pofperf.PofMessageDecoder;
import nnnmc.seanet.controller.pofperf.PofMessageEncoder;
import nnnmc.seanet.controller.pofperf.PofSwitch;
import nnnmc.seanet.controller.pofperf.PofSwitchPort;
import nnnmc.seanet.controller.pofperf.PofSwitchState;
import nnnmc.seanet.controller.pofperf.SimplePofSwitch;
import nnnmc.seanet.controller.pofperf.util.GetRandomIP;
import nnnmc.seanet.controller.pofperf.util.RandomUtil;
import org.jboss.netty.bootstrap.ClientBootstrap;
import org.jboss.netty.channel.Channel;
import org.jboss.netty.channel.ChannelPipeline;
import org.jboss.netty.channel.ChannelPipelineFactory;
import org.jboss.netty.channel.Channels;
import org.jboss.netty.channel.socket.nio.NioClientSocketChannelFactory;
import org.onlab.packet.Ethernet;
import org.onlab.packet.IP;
import org.onlab.packet.Ip4Address;
import org.onlab.packet.MacAddress;
import org.onosproject.floodlightpof.protocol.OFControllerRole;
import org.onosproject.floodlightpof.protocol.OFFlowMod;
import org.onosproject.floodlightpof.protocol.OFMessage;
import org.onosproject.floodlightpof.protocol.OFPacketIn;
import org.onosproject.floodlightpof.protocol.OFPacketOut;
import org.onosproject.floodlightpof.protocol.instruction.OFInstruction;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionOutput;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionType;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.TimerTask;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class FlowModTest {
    //"192.168.186.11"
    public static List<String> controllerIps = new ArrayList<String>();

    public static int controllerPort = 6643;

    public static boolean enableReplyArp = true;
    public static int deviceNum = 1;
    public static int rate = 1;
    public static long time = 20000;
    public static long total = deviceNum*rate*time;

    public static AtomicLong packetInTimeTotal = new AtomicLong(0);
    public static AtomicLong packetOutTimeTotal = new AtomicLong(0);
    public static AtomicLong flowModTimeTotal = new AtomicLong(0);
    public static AtomicLong packetInCount = new AtomicLong(0);
    public static AtomicLong packetOutCount = new AtomicLong(0);
    public static AtomicLong flowModCount = new AtomicLong(0);

    public static int executionInterval = 0;
    public static int executionTimes = 0;

    public static void main(String[] args) {
        System.out.println("start...");
        //controllerIps.add("192.168.150.210");
        if(args.length >= 6) {
            if(args[0].equals("false")) {
                enableReplyArp = false;
            } else {
                enableReplyArp = true;
            }
            deviceNum = Integer.valueOf(args[1]);
            rate = Integer.valueOf(args[2]);
            time = Long.valueOf(args[3]);
            for(int i=0;i<args.length-5;i++) {
                controllerIps.add(args[4+i]);
            }
            controllerPort = Integer.valueOf(args[args.length-1]);
            total = deviceNum*rate*time;
        }

        System.out.println("enableReplyArp="+enableReplyArp+
                ",deviceNum="+deviceNum+
                ",rate="+rate+
                ",time="+time+
                ",controllerIps="+controllerIps+
                ",controllerPort="+controllerPort);

        if(rate >= 1000){
            executionInterval = 1;
            executionTimes = rate/1000;
        } else if(rate >= 100) {
            executionInterval = 10;
            executionTimes = rate/100;
        } else if(rate >= 10){
            executionInterval = 100;
            executionTimes = rate/10;
        } else {
            executionInterval = 1000;
            executionTimes = rate;
        }

        ScheduledExecutorService executor = Executors.newScheduledThreadPool(Runtime.getRuntime().availableProcessors()/2);

        ClientBootstrap bootstrap = null;
        try {
            //bootstrap
            bootstrap = new ClientBootstrap(new NioClientSocketChannelFactory(Executors.newCachedThreadPool(), Executors.newCachedThreadPool(), Runtime.getRuntime().availableProcessors()/2));
            bootstrap.setPipelineFactory(new ChannelPipelineFactory() {
                @Override
                public ChannelPipeline getPipeline() throws Exception {
                    return Channels.pipeline(new PofMessageDecoder(), new PofMessageEncoder(), new PofChannelHandler());
                }
            });
            List<SimplePofSwitch> switchList=new ArrayList<SimplePofSwitch>();
            List<Host> h1List=new ArrayList<Host>();
            List<Host> h2List=new ArrayList<Host>();

            AtomicInteger idGen = new AtomicInteger(2000);

            for(int i=0;i<deviceNum;i++) {
                SimplePofSwitch pofSwitch = new FlowModTest().new TestPacketOutPofswitch(1+i+idGen.getAndIncrement(),2,controllerIps,controllerPort,true,bootstrap);

                Host h1 = new Host("192.168.150.143", "A4:BB:CC:EE:11:22");
                h1.setReplyArp(enableReplyArp);
                h1.connect(pofSwitch.getPort(0));

                Host h2 = new Host("192.168.100.10", "FF:BB:CC:EE:11:33");
                h2.connect(pofSwitch.getPort(1));
                h2.setReplyArp(enableReplyArp);

                h1List.add(h1);
                h2List.add(h2);

                pofSwitch.start();

                switchList.add(pofSwitch);
            }


            for(int j=0;j<120;j++) {
                boolean allActive=true;
                for(int i=0;i<deviceNum;i++) {
                    PofSwitch pofSwitch = switchList.get(i);
                    if(pofSwitch.getState() != PofSwitchState.ACTIVE) {
                        allActive=false;
                        break;
                    }
                }
                if(allActive) {
                    break;
                }
                Thread.sleep(1000);
                System.out.println("Wait for the pof switch to enter the active state");
            }

            boolean allActive=true;
            for(int i=0;i<deviceNum;i++) {
                PofSwitch pofSwitch = switchList.get(i);
                if(pofSwitch.getState() != PofSwitchState.ACTIVE) {
                    allActive=false;
                    break;
                }
            }

            while(controllerIps.size()>1) {


                int master[]=new int[controllerIps.size()];
                for(int i=0;i<deviceNum;i++) {
                    SimplePofSwitch pofSwitch = switchList.get(i);
                    String masterIp=pofSwitch.getMaster();
                    if(masterIp!=null) {
                        for(int j=0;j<controllerIps.size();j++) {
                            if(masterIp.equals(controllerIps.get(j))) {
                                master[j]++;
                            }
                        }
                    }
                }
                int max=0;
                int min=Integer.MAX_VALUE;
                for(int j=0;j<controllerIps.size();j++) {
                    if(max<master[j]) {
                        max=master[j];
                    }
                    if(min>master[j]) {
                        min=master[j];
                    }
                }
                System.out.println("max = "+max+" min = "+min);
                if(max-min<=1) {

                    break;
                }

                Thread.sleep(5000);
            }

            Thread.sleep(10000);

            if(!allActive) {
                for(int i=0;i<deviceNum;i++) {
                    PofSwitch pofSwitch = switchList.get(i);
                    pofSwitch.stop();
                }
                bootstrap.shutdown();
                System.out.println("status error, test end");
            }else {
                System.out.println("start sending");
                for(int i=0;i<deviceNum;i++) {
                    PofSwitch pofSwitch = switchList.get(i);
                    Host h1=h1List.get(i);
                    Host h2=h2List.get(i);
                    TimerTask packetInTask = new FlowModTest().new Task(pofSwitch, h1, h2);
                    executor.scheduleAtFixedRate(packetInTask, 0, executionInterval, TimeUnit.MILLISECONDS);
                }
            }

            SimpleDateFormat sdf = new SimpleDateFormat("yyyy/MM/dd HH:mm:ss");
            long lastTime=System.currentTimeMillis();
            long lastPacketInCount=0;
            long lastPacketOutCount=0;
            long lastFlowModCount=0;
            while(true) {
                Thread.sleep(5000);
                long curTime=System.currentTimeMillis();
                long curPacketInCount=packetInCount.get();
                long curPacketOutCount=packetOutCount.get();
                long curFlowModCount=flowModCount.get();

                Date date = new Date();
                System.out.println(sdf.format(date) + " packetIn rate: " + (curPacketInCount - lastPacketInCount)*1000D/(curTime-lastTime) + "/s");
                System.out.println(sdf.format(date) + " packetOut rate: " + (curPacketOutCount - lastPacketOutCount)*1000D/(curTime-lastTime) + "/s");
                if(enableReplyArp) {
                    System.out.println(sdf.format(date) + " flowMod rate: " + (curFlowModCount - lastFlowModCount)*1000D/(curTime-lastTime) + "/s");
                    System.out.println(sdf.format(date) + " packetIn: " + curPacketInCount + " flowMod: " + curFlowModCount);
                }

                lastTime=curTime;
                lastPacketInCount=curPacketInCount;
                lastPacketOutCount=curPacketOutCount;
                lastFlowModCount=curFlowModCount;


                if(enableReplyArp && (curFlowModCount>=total)) {
                    long packetInTime = packetInTimeTotal.get();
                    long flowModTime = flowModTimeTotal.get();
                    System.out.println(sdf.format(date) + " flowMod avg delay: " + (flowModTime - packetInTime)*1.0D/(1000D*1000D*curFlowModCount) + "s");
                }

                if(curPacketOutCount>=total) {
                    long packetInTime = packetInTimeTotal.get();
                    long packetOutTime = packetOutTimeTotal.get();
                    System.out.println(sdf.format(date) + " packetOut avg delay: " + (packetOutTime - packetInTime)*1.0D/(1000D*1000D*curPacketOutCount) + "s");
                }

                if(enableReplyArp){
                    if((curFlowModCount>=total) && (curPacketOutCount>=total)) {
                        break;
                    }
                }else {
                    if(curPacketOutCount>=total) {
                        break;
                    }
                }
            }

            for(int i=0;i<deviceNum;i++) {
                PofSwitch pofSwitch = switchList.get(i);
                pofSwitch.stop();
            }
            bootstrap.shutdown();
            executor.shutdown();
            System.out.println("end");

        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException(e);
        }
    }

    public void execute(PofSwitch pofSwitch, Host h1, Host h2) {
        for(int i = 0; i < executionTimes; i++) {
            if(packetInCount.get()<total) {
                packetInCount.incrementAndGet();
                packetInTimeTotal.addAndGet(System.nanoTime()/1000);
                // h1.arp(h2.getIp(),Ethernet.VLAN_UNTAGGED,Ethernet.VLAN_UNTAGGED);
                // h1.arp(h2.getIp(),(short)117,Ethernet.VLAN_UNTAGGED);
                Ip4Address senderIp = Ip4Address.valueOf(h1.getIp());
                MacAddress senderMac = MacAddress.valueOf(h1.getMac());
                Ip4Address targetIp = Ip4Address.valueOf(h2.getIp());
                Ethernet arpRequest = Host.buildArpRequest(senderMac.toBytes(), senderIp.toOctets(), targetIp.toOctets(),
                        (short) 117, Ethernet.VLAN_UNTAGGED);
                Ethernet arpReply = Host.buildArpReply(senderIp, senderMac, arpRequest);
                pofSwitch.packetInPacket(arpReply.serialize(), (short) 0, (short) 0);
            }
        }
    }



    class TestPacketOutPofswitch extends SimplePofSwitch {
        public TestPacketOutPofswitch(int id, int portNum,List<String> controllerIps,int port,boolean reconnect,ClientBootstrap bootstrap) {
            super(id, portNum,controllerIps,port,reconnect,bootstrap);
        }
        @Override
        public void notifyPacketOut(OFPacketOut msg) {
            packetOutTimeTotal.addAndGet(System.nanoTime()/1000);
            packetOutCount.addAndGet(1);

            OFPacketOut packetOut=(OFPacketOut)msg;
            List<OFInstruction> insList=packetOut.getInstructionList();
            for(int i=0;i<insList.size();i++) {
                OFInstruction ins=insList.get(i);
                if(OFInstructionType.OUTPUT.equals(ins.getType())){
                    OFInstructionOutput insOutput=(OFInstructionOutput)ins;
                    sendPacket(getPort(insOutput.getPortId()),packetOut.getPacketData());
                }
            }
        }

        @Override
        public void notifyFlowMod(OFFlowMod msg) {
            flowModTimeTotal.addAndGet(System.nanoTime()/1000);
            flowModCount.addAndGet(1);
        }

        @Override
        public void packetInPacket(byte[] pkt, short portId, short tableId) {
            List<OFMessage> msglist = new ArrayList<OFMessage>();
            OFPacketIn packetIn=new OFPacketIn();
            packetIn.setBufferId(0xffffffff);
            packetIn.setTotalLength((short)pkt.length);
            packetIn.setReason(OFPacketIn.OFPacketInReason.OFPR_NO_MATCH);
            packetIn.setTableId(tableId);
            packetIn.setCookie(System.nanoTime());
            packetIn.setDeviceId(this.getId());
            packetIn.setSlotId((short)0);
            packetIn.setPortId(portId);
            packetIn.setPacketData(pkt);
            msglist.add(packetIn);

            for (int i = 0; i < channels.size(); i++) {
                PofChannel pofChannel = channels.get(i);
                if (pofChannel.getRole().equals(OFControllerRole.ROLE_MASTER) && getState() == PofSwitchState.ACTIVE) {
                    Channel channel = pofChannel.getChannel();
                    if (channel != null && channel.isWritable()){
                        channel.write(msglist);
                    }
                }
            }
        }
    }



    class Task extends TimerTask {
        private PofSwitch pofSwitch;
        private Host h1;
        private Host h2;

        public Task(PofSwitch pofSwitch, Host h1, Host h2) {
            this.pofSwitch = pofSwitch;
            this.h1 = h1;
            this.h2 = h2;
        }

        @Override
        public void run() {
            execute(pofSwitch,h1,h2);
        }
    }
}

