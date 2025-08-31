package nnnmc.seanet.controller.hostStartMonitoringIpTest;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.osgi.service.component.ComponentContext;
import org.onosproject.cfg.ComponentConfigService;
import org.onosproject.cli.AbstractShellCommand;
import org.onlab.packet.ARP;
import org.onlab.packet.Ethernet;
import org.onlab.packet.Ip4Address;
import org.onlab.packet.MacAddress;
import org.onlab.packet.VlanId;
import org.onlab.util.Tools;
import org.onosproject.cluster.ClusterService;
import org.onosproject.cluster.NodeId;
import org.onosproject.core.ApplicationId;
import org.onosproject.core.CoreService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.common.collect.Lists;
import com.google.common.collect.Sets;

import org.onosproject.mastership.MastershipService;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.FlowRuleService;

import org.onosproject.net.host.HostService;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceAdminService;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.neighbour.NeighbourResolutionService;
import org.onosproject.net.packet.InboundPacket;
import org.onosproject.net.packet.PacketContext;
import org.onosproject.net.packet.PacketProcessor;
import org.onosproject.net.packet.PacketService;

import java.util.Dictionary;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static com.google.common.base.Strings.isNullOrEmpty;
import static nnnmc.seanet.controller.hostStartMonitoringIpTest.OsgiPropertyConstants.START_MONITORING_RECORD_DEFAULT_VALUE;
import static nnnmc.seanet.controller.hostStartMonitoringIpTest.OsgiPropertyConstants.startMonitoringRecordEnabled;
import static org.onlab.util.Tools.groupedThreads;

@Component(immediate = true, property = { startMonitoringRecordEnabled + ":Boolean=" + START_MONITORING_RECORD_DEFAULT_VALUE })
public class StartMonitoringIpTestApp {
	
	private final  Logger log = LoggerFactory.getLogger(getClass());
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected FlowRuleService flowRuleService;
    
	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected CoreService coreService;
	
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ClusterService clusterService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected MastershipService mastershipService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ComponentConfigService componentConfigService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceService deviceService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected HostService hostService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected InterfaceService interfaceService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected NeighbourResolutionService neighbourService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected InterfaceAdminService interfaceAdminService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected PacketService packetService;

    private ExecutorService executor;
    protected boolean startMonitoringRecordEnabled = START_MONITORING_RECORD_DEFAULT_VALUE;
    
    private Set<Ip4Address> startMonitoringIpSet = Sets.newConcurrentHashSet();
    
    private void readComponentConfiguration(ComponentContext context) {
    	 Dictionary<?, ?> properties = context.getProperties();
    	 
    	 String enabledString = Tools.get(properties, "startMonitoringRecordEnabled");
    	 startMonitoringRecordEnabled = isNullOrEmpty(enabledString) || Boolean.parseBoolean(enabledString.trim());
    }
    
    @Modified
    public void modified(ComponentContext context) {
    	readComponentConfiguration(context);
    }    

	protected ApplicationId appId;
	private NodeId local;
	
	 private InternalPacketProcessor processor = new InternalPacketProcessor();
		private class InternalPacketProcessor implements PacketProcessor {
	        @Override
	        public void process(PacketContext context) {
	        	InboundPacket pkt = context.inPacket();
	        	Ethernet ether = pkt.parsed();
	        	
	        	if(ether.getEtherType() == Ethernet.TYPE_ARP) {
	        		ARP arp = (ARP) ether.getPayload();
	        		MacAddress hostMac = MacAddress.valueOf(arp.getSenderHardwareAddress());
    				Ip4Address hostIp = Ip4Address.valueOf(arp.getSenderProtocolAddress());
	        		
	        		if(arp.getOpCode() == ARP.OP_REQUEST) {
	        			executor.execute(() -> {
	        				hostService.startMonitoringIp(hostIp);
	        				startMonitoringIpSet.add(hostIp);
	        				
	        				if(startMonitoringRecordEnabled) {
	        					log.info(">>>>>>>> startMonitoringIp <<<<<<<< hostIp = "+hostIp.toString() +";   hostMac = "+hostMac.toString()+";   count = "+startMonitoringIpSet.size()+"\n");
	        				}
	        				
	               		});
	        		}
	        	}
	        }
		}
	
	
	private void configureInterfInfo(String mac,String vlan,String[] ips,String connectPoint,String name) {
		List<InterfaceIpAddress> ipAddresses = Lists.newArrayList();
        if (ips != null) {
            for (String strIp : ips) {
                ipAddresses.add(InterfaceIpAddress.valueOf(strIp));
            }
        }

        MacAddress macAddr = mac == null ? null : MacAddress.valueOf(mac);
        VlanId vlanId = vlan == null ? VlanId.NONE : VlanId.vlanId(Short.parseShort(vlan));
		Interface intf = new Interface(name,ConnectPoint.deviceConnectPoint(connectPoint),ipAddresses, macAddr, vlanId);
    	
    	interfaceAdminService.add(intf);
    	
    	log.info("Interface added***** interface={}",intf);
	}
	
	private void removeInterfInfo(String connectPoint,String name) {
		interfaceAdminService.remove(ConnectPoint.deviceConnectPoint(connectPoint),name);
		log.info("Interface removed***** connectPoint={}",connectPoint);
	}
	
    
	@Activate
	public void activate(ComponentContext context) {
		appId = coreService.registerApplication("org.onosproject.startMonitoringIpTestApp");
		local = clusterService.getLocalNode().id();
		executor = Executors.newSingleThreadExecutor(groupedThreads("onos/seanet/startMonitoringIpTestApp", "build-%d", log));
		
		startMonitoringIpSet.clear();
		
		componentConfigService.registerProperties(getClass());
		interfaceAdminService = AbstractShellCommand.get(InterfaceAdminService.class);
        modified(context);	
        
        {
        	String dpid = "pof:"+String.format("%016x", 5);

//        	interface-add -m A4:23:05:00:50:00 -i 10.0.0.1/8  pof:0000000000000005/5 veth10
        	String[] ips = new String[1];
        	ips[0] = "10.0.0.1/8";
        	configureInterfInfo("A4:23:05:00:05:05",null,ips,dpid+"/5","veth10");
        }
        
        packetService.addProcessor(processor, PacketProcessor.observer(100));
		       
        log.info("activate");
	}
	

	@Deactivate
	public void deactivate(ComponentContext context) {
		removeInterfInfo("pof:0000000000000005/5","veth10");
		
		for(Ip4Address hostIp : startMonitoringIpSet) {
			hostService.stopMonitoringIp(hostIp);
		}
       
		packetService.removeProcessor(processor);
		componentConfigService.unregisterProperties(getClass(), false);
		executor.shutdown();
		
		log.info("deactivate");
	}
 
}