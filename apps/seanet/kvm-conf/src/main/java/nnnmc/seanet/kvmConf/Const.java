package nnnmc.seanet.kvmConf;

import java.util.Set;

import com.google.common.collect.Sets;

public class Const {
	public static final String LIBVIRT_CONNECT_URL = "qemu:///system";
	
	//ovs
	public static int OVSDB_PORT_NUM = 6641;
	public static String OVSDB_IP = "127.0.0.1";
	public static String VXLAN_LOCAL_IP = "127.0.0.1";
	public static String VXLAN_REMOTE_IP = "127.0.0.1";
	public static int VXLAN_SEND_PORT = 4788;
	public static String VXLAN_SEND_IP = "127.0.0.1";
	public static int VXLAN_LISTEN_PORT = 4789;
	public static String VXLAN_LISTEN_IP = "127.0.0.1";
	
	//kvm
	public static final String VM_NAME_PREFIX = "routing-vm-";
	public static final int VM_NUM = 20;
	public static final int VM_PORT_NUM = 16;
	public static String SEPARATOR_OF_MAC = ":";
	public static final String BRIDGE_NAME_PREFIX = "ovsbr";
	public static final String VXLAN_NAME_PREFIX = "vxlan";
	public static final String MANAGEMENT_NET_NAME = "management";
	public static final String DEFAULT_NET_NAME = "default";
	public static final String VM_IP_PREFIX = "192.168.122.";
	public static final long VM_MEM_SIZE_KIB = 512L*1024L;
	public static final int VM_MEM_CPU = 1;
	public static final String VM_VOL_PATH = "/home/libvirt/images/";
	public static final String VM_STORAGE_POOL_NAME = "default";
	public static final String BASIC_VM_STORAGE_VOL_NAME = "basic.img";
	public static final String DEFAULT_POOL_NAME = "default";
	
	//quagga/frr
	public static final String LINE_END = "\n";
	public static final String DAEMONS_CONF_NAME = "daemons";
	public static final String ZEBRA_CONF_NAME = "zebra.conf";
	public static final String INTERFACE_CONF_NAME = "interface.conf";
	public static final String ISISD_CONF_NAME = "isisd.conf";
	public static final String OSPFD_CONF_NAME = "ospfd.conf";
	public static final String OSPF6D_CONF_NAME = "ospf6d.conf";
	public static final String STATICD_CONF_NAME = "staticd.conf";
	public static final String CLEAR_CONF_NAME = "shutdown.conf";
	public static final String PROTOCOL_TYPE_OSPFV2 = "ospfv2";
	public static final String PROTOCOL_TYPE_OSPFV3 = "ospfv3";
	public static final String PROTOCOL_TYPE_ISIS = "isis";
	public static final String ISIS_HELLO_TIME = "hello-interval";
	public static final String P2P_HELLO = "network";
	public static final String ISIS_CIRCUIT_TYPE = "circuit-type";
	public static final String ISIS_MULTIPLIER = "hello-multiplier";
	public static final String ISIS_LSP_INTERVALTIME = "lsp-interval";
	public static final String ISIS_METRIC = "metric";
	public static final String ISIS_PRIORITY = "priority";
	public static final String ISIS_LSP_RETRANSIMIT_INTERVAL = "retransmit-interval";
	public static final String ISIS_LSP_GEN_INTERVAL = "lsp-gen-interval";
	public static final String ISIS_LSP_REFRESH_INTERVAL = "lsp-refresh-interval";
	public static final String ISIS_MAX_LSP_LIFETIME = "max-lsp-lifetime";
	public static final String PROTOCOL_TYPE_STATIC = "static";
	public static final String STATIC_IPV4_DEFAULT_ROUTE = "0.0.0.0/0";
	public static final String STATIC_IPV6_DEFAULT_ROUTE = "::/0";
	public static final String TYPE_AREA = "area";
	public static final String TYPE_LEVEL = "level";
	public static final String OSPF_DEAD_INTERVAL = "dead-interval";

	//route id
	public static final String POF_ROUTER_ID = "192.168.122.";
	public static final String P4_ROUTER_ID = "192.168.123.";

	
	
	//流表过滤
	//public static final Set<Integer> TABLE_ID_SET = Sets.newHashSet(0, 4, 6, 20, 30, 40, 11, 60, 61);
	public static final Set<Integer> TABLE_ID_SET = Sets.newHashSet(0, 4, 6, 60, 61);
	public static final Set<Integer> TABLE_ID_SET_P4 = Sets.newHashSet(0, 1, 2, 4, 6, 11, 40, 41, 60, 61);
}
