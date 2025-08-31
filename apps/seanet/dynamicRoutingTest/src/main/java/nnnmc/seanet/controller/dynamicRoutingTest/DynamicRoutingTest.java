package nnnmc.seanet.controller.dynamicRoutingTest;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.osgi.service.component.ComponentContext;
import org.onosproject.cfg.ComponentConfigService;
import org.onosproject.cli.AbstractShellCommand;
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

import nnnmc.seanet.controller.api.DynamicRoutingEntry;
import nnnmc.seanet.controller.api.DynamicRoutingService;

import org.onosproject.mastership.MastershipService;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.FlowRuleService;

import org.onosproject.net.host.HostService;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceAdminService;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.neighbour.NeighbourResolutionService;
import org.onosproject.net.packet.PacketService;

import java.util.Dictionary;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

import static nnnmc.seanet.controller.dynamicRoutingTest.OsgiPropertyConstants.DYNAMIC_ROUTING_VM_NUMBER_DEFAULT_VALUE;
import static nnnmc.seanet.controller.dynamicRoutingTest.OsgiPropertyConstants.dynamicRoutingVMNumber;
import static nnnmc.seanet.controller.dynamicRoutingTest.OsgiPropertyConstants.DYNAMIC_ROUTING_VM_PORT_NUM_DEFAULT_VALUE;
import static nnnmc.seanet.controller.dynamicRoutingTest.OsgiPropertyConstants.dynamicRoutingVMPortNumber;
import static nnnmc.seanet.controller.dynamicRoutingTest.OsgiPropertyConstants.DYNAMIC_ROUTING_TYPE_DEFAULT_VALUE;
import static nnnmc.seanet.controller.dynamicRoutingTest.OsgiPropertyConstants.dynamicRoutingType;
import static nnnmc.seanet.controller.dynamicRoutingTest.OsgiPropertyConstants.topologyType;
import static nnnmc.seanet.controller.dynamicRoutingTest.OsgiPropertyConstants.TOPOLOGY_TYPE_DEFAULT_VALUE;

import static org.onlab.util.Tools.groupedThreads;

@Component(immediate = true, property = { 
		dynamicRoutingVMNumber + ":Integer=" + DYNAMIC_ROUTING_VM_NUMBER_DEFAULT_VALUE,
		dynamicRoutingVMPortNumber + ":Integer=" + DYNAMIC_ROUTING_VM_PORT_NUM_DEFAULT_VALUE,
		dynamicRoutingType + ":String=" + DYNAMIC_ROUTING_TYPE_DEFAULT_VALUE,
		topologyType + ":String=" + TOPOLOGY_TYPE_DEFAULT_VALUE})
public class DynamicRoutingTest {
	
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
    protected DynamicRoutingService dynamicRoutingService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected PacketService packetService;

    
    private ExecutorService executor;
    protected static AtomicLong dynamicRoutingVMNumber = new AtomicLong(DYNAMIC_ROUTING_VM_NUMBER_DEFAULT_VALUE);
    protected static AtomicLong dynamicRoutingVMPortNumber = new AtomicLong(DYNAMIC_ROUTING_VM_PORT_NUM_DEFAULT_VALUE);
    protected String dynamicRoutingType = DYNAMIC_ROUTING_TYPE_DEFAULT_VALUE;
    protected String topologyType = TOPOLOGY_TYPE_DEFAULT_VALUE;
    
    protected static int port0SubNetOfFirstVM = dynamicRoutingVMNumber.intValue();
    
    private static Set<String> set = Sets.newConcurrentHashSet();

    //动态路由参数配置dr-add pof:0000000000000005/1 ospfv2 area 0
    private String option1 = "ospfv2";
    private String option2 = "area";
    private String option3 = "0";
    
    
    private void readComponentConfiguration(ComponentContext context) {
    	 Dictionary<?, ?> properties = context.getProperties();
    	 dynamicRoutingVMNumber = new AtomicLong(Tools.getIntegerProperty(properties, "dynamicRoutingVMNumber", DYNAMIC_ROUTING_VM_NUMBER_DEFAULT_VALUE));
    	 dynamicRoutingVMPortNumber = new AtomicLong(Tools.getIntegerProperty(properties, "dynamicRoutingVMPortNumber", DYNAMIC_ROUTING_VM_PORT_NUM_DEFAULT_VALUE));
    	 dynamicRoutingType = Tools.get(properties, "dynamicRoutingType");
    	 topologyType = Tools.get(properties, "topologyType");
    	 
    	 log.info("******** dynamicRoutingVMNumber={}, dynamicRoutingVMPortNumber={}, dynamicRoutingType={}, topologyType={} *******",
    			 dynamicRoutingVMNumber,dynamicRoutingVMPortNumber,dynamicRoutingType,topologyType);
    }
    
    @Modified
    public void modified(ComponentContext context) {
    	readComponentConfiguration(context);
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
	}
	
	private void removeInterfInfo(String connectPoint,String name) {
		interfaceAdminService.remove(ConnectPoint.deviceConnectPoint(connectPoint),name);
	}
	
	
	private void configureDynamicRoutingInterfInfo(String port,String option1,String option2,String option3) {

		DynamicRoutingEntry dynamicRoutingEntry = new DynamicRoutingEntry(port, option1, option2, option3);
		dynamicRoutingService.adminAdd(dynamicRoutingEntry);
	}
	
	private void delDynamicRoutingInterfInfo(String port,String option1,String option2,String option3) {
		DynamicRoutingEntry dynamicRoutingEntry = new DynamicRoutingEntry(port, option1, option2, option3);
		dynamicRoutingService.adminDel(dynamicRoutingEntry);
	}
	
	private void executeDynamicRoutingConfig(DeviceId deviceId) {		
		dynamicRoutingService.executeDynamicRoutingConfig(deviceId.toString());
	}
	
	
	protected ApplicationId appId;
	private NodeId local;

	@Activate
	public void activate(ComponentContext context) {
		appId = coreService.registerApplication("org.onosproject.dynamicRoutingTest");
		local = clusterService.getLocalNode().id();
		executor = Executors.newSingleThreadExecutor(groupedThreads("onos/seanet/dynamicRoutingTest", "build-%d", log));

		componentConfigService.registerProperties(getClass());
		interfaceAdminService = AbstractShellCommand.get(InterfaceAdminService.class);

        modified(context);	
        
        if(dynamicRoutingType.equals("ospfv3")) {
        	option1 = "ospfv3";
        	option3 = "0.0.0.0";
        }else if(dynamicRoutingType.equals("isis")) {
        	option1 = "isis";
        	option3 = "10";
        }else if(dynamicRoutingType.equals("isisv6")) {
        	option1 = "isis";
        	option3 = "10";
        }
        
        port0SubNetOfFirstVM = dynamicRoutingVMNumber.intValue();
        
        for(int i=1; i<=port0SubNetOfFirstVM;i++) {
        	
        	String dpid = "pof:"+String.format("%016x", i);
        	DeviceId deviceId = DeviceId.deviceId(dpid);
        	configurePofDeviceInfo(deviceId);
        	
    		log.info("*********** dynamicRouting activate,dpid={}, deviceId={} ",dpid,deviceId); 	
        }
  
        log.info("activate");
	}
	
	
	@Deactivate
	public void deactivate(ComponentContext context) {  
		
		componentConfigService.unregisterProperties(getClass(), false);
		executor.shutdown();
		
		log.info("deactivate");
	}
	
	
    
	private void configurePofDeviceInfo(DeviceId deviceId) {
		if (deviceId.toString().startsWith("pof")) {

			switch (dynamicRoutingType) {
			case "ospfv2": {
				configurePofDeviceInfoForOspfv2OrISIS(deviceId);
			}
				break;

			case "ospfv3": {
				configurePofDeviceInfoForOspfv3OrISISv6(deviceId);
			}
				break;

			case "isis": {
				configurePofDeviceInfoForOspfv2OrISIS(deviceId);
			}
				break;

			case "isisv6": {
				configurePofDeviceInfoForOspfv3OrISISv6(deviceId);
			}
				break;
				
			default:
				break;
			}
		}
	}
	
	
	private void configurePofDeviceInfoForOspfv3OrISISv6(DeviceId deviceId) {
		
		String[] ips = new String[1];
		String ip = "2400:dd01:1037:11::1";
		
		if(topologyType.equals("linear")) {
			//前一个交换机的1口，连下一个交换机的0口，以此类推
    		{
    			//port 0
    			ip = "2400:dd01:1037:11::"+dynamicRoutingVMNumber.intValue()+":2";
    			ips[0] = ip+"/120";
    			String port = deviceId.toString()+"/"+0;
    			configureInterfInfo(getMac(),null,ips,port,"veth"+dynamicRoutingVMNumber.intValue()+"0");
    			configureDynamicRoutingInterfInfo(port,option1,option2,option3);
    		}
    		
    		{
    			//port 1
    			ip = "2400:dd01:1037:11::"+dynamicRoutingVMNumber.decrementAndGet()+":1";
    			dynamicRoutingVMNumber.getAndIncrement();
    			ips[0] = ip+"/120";
    			String port = deviceId.toString()+"/"+1;
    			configureInterfInfo(getMac(),null,ips,port,"veth"+dynamicRoutingVMNumber.intValue()+"1");
    			configureDynamicRoutingInterfInfo(port,option1,option2,option3);
    		}
		}
		
		try {
			Thread.sleep(1000);
		} catch (InterruptedException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		
		executeDynamicRoutingConfig(deviceId);
		dynamicRoutingVMNumber.decrementAndGet();
	}
	

	private void configurePofDeviceInfoForOspfv2OrISIS(DeviceId deviceId) {
		
		String[] ips = new String[1];
		String ip = "10.0.0.1";
		
		if(topologyType.equals("ring")) {
    		//前一个交换机的1口，连下一个交换机的0口，以此类推
    		{
    			//port 0
    			ip = "10.0."+dynamicRoutingVMNumber.intValue()+".2";
    			ips[0] = ip+"/24";
    			String port = deviceId.toString()+"/"+0;
    			configureInterfInfo(getMac(),null,ips,port,"veth"+dynamicRoutingVMNumber.intValue()+"0");
    			configureDynamicRoutingInterfInfo(port,option1,option2,option3);
    		}
    		
    		if(dynamicRoutingVMNumber.intValue() == 1){
    			//最后一个交换机的1口连第一个交换机的0口，这两个端口的ip应该在一个子网内
        		{
        			//port 1
        			ip = "10.0."+port0SubNetOfFirstVM+".1";
        			ips[0] = ip+"/24";
        			String port = deviceId.toString()+"/"+1;
        			configureInterfInfo(getMac(),null,ips,port,"veth"+port0SubNetOfFirstVM+"1");
        			configureDynamicRoutingInterfInfo(port,option1,option2,option3);
        		}
        		
    		}else{
    			
        		{
        			//port 1
        			ip = "10.0."+dynamicRoutingVMNumber.decrementAndGet()+".1";
        			dynamicRoutingVMNumber.getAndIncrement();
        			ips[0] = ip+"/24";
        			String port = deviceId.toString()+"/"+1;
        			configureInterfInfo(getMac(),null,ips,port,"veth"+dynamicRoutingVMNumber.intValue()+"1");
        			configureDynamicRoutingInterfInfo(port,option1,option2,option3);
        		}
    		}

    	}else {

    		//前一个交换机的1口，连下一个交换机的0口，以此类推
    		{
    			//port 0
    			ip = "10.0."+dynamicRoutingVMNumber.intValue()+".2";
    			ips[0] = ip+"/24";
    			String port = deviceId.toString()+"/"+0;
    			configureInterfInfo(getMac(),null,ips,port,"veth"+dynamicRoutingVMNumber.intValue()+"0");
    			configureDynamicRoutingInterfInfo(port,option1,option2,option3);
    		}
    		
    		{
    			//port 1
    			ip = "10.0."+dynamicRoutingVMNumber.decrementAndGet()+".1";
    			dynamicRoutingVMNumber.getAndIncrement();
    			ips[0] = ip+"/24";
    			String port = deviceId.toString()+"/"+1;
    			configureInterfInfo(getMac(),null,ips,port,"veth"+dynamicRoutingVMNumber.intValue()+"1");
    			configureDynamicRoutingInterfInfo(port,option1,option2,option3);
    		}

    	}
    	
    	try {
			Thread.sleep(1000);
		} catch (InterruptedException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		
		executeDynamicRoutingConfig(deviceId);
		dynamicRoutingVMNumber.decrementAndGet();
	}
	
	
	public static String getRandomIP(int a,int b,int c, int d) {
		 
		// ip范围 简单来说就是对于a.b.c.d的IP地址：Sum = a*256*256*256+b*256*256+c*256+d的值是唯一的，而且递增的
		
		int[][] range = { 
				{(int)(a*256*256*256+b*256*256+c*256+d),(int)(a*256*256*256+b*256*256+c*256+254)},//10.0.0.2-10.255.255.254
		};
		
		Random rdint = new Random();
		int index = rdint.nextInt(1);
		String ip = numToip(range[index][0] + new Random().nextInt(range[index][1] - range[index][0]));
		return ip;
	}
 
	/*
	 * 将十进制转换成IP地址
	 */
	private static String numToip(int ip) {
		int[] b = new int[4];
		String x = "";
		b[0] = (int) ((ip >> 24) & 0xff);
		b[1] = (int) ((ip >> 16) & 0xff);
		b[2] = (int) ((ip >> 8) & 0xff);
		b[3] = (int) (ip & 0xff);
		x = Integer.toString(b[0]) + "." + Integer.toString(b[1]) + "." + Integer.toString(b[2]) + "." + Integer.toString(b[3]);
 
		return x;
	}
	
	public static String getMac() {
		String macStr = getRandomMac();
		
		if(set.isEmpty()) {
    		set.add(macStr);
    		return macStr;
    	}
		
		//mac的ip和mac不能重复,且主机mac不能为广播地址和组播地址
		while(set.contains(macStr) || MacAddress.valueOf(macStr).isBroadcast() || MacAddress.valueOf(macStr).isMulticast()) {
			macStr = getRandomMac();
		}
		
		set.add(macStr);
		return macStr;
	}
	
	
 
    //	"A4:23:05:00:05:05"
	public static String getRandomMac() {
		StringBuffer sb = new StringBuffer();
    	sb.append("A4:23:");
    	Random random = new Random();
    	for(int i = 0; i < 4; i++) {
    		sb.append(String.format("%02x", random.nextInt(0xff)));
    		if(i != 3) {
    			sb.append(':');
    		}
    	}
    	
        return sb.toString();
    }

}