TODO
1，区分子网路由和主机路由的优先级，方便更新流表


静态配置POF交换机路由

1，ONOS已经具备配置接口地址，并回复ARP请求的功能
2，增加cli配置设备路由，并保存配置
device-route-add of:0000000000000001 10.100.0.0/24 10.100.0.1
device-route-del of:0000000000000001 10.100.0.0/24 10.100.0.1
device-routes of:0000000000000001

3，下发流表
当配置路由时下发流表
当删除路由是删除流表
当接收到ARP请求时下发流表
当接收到ARP响应时下发流表


4，当收到packet_in时，如果下一跳网关是POF交换机，取pkt的目的IP请求ARP，否则以网关IP请求ARP


如果deviceroute新增、删除，会影响该设备下一跳和已经计算出来的路由，需重新计算路由，更新流表项，涉及新增、删除、更新
如果interface改变，会影响从该设备接收和发出数据包的处理，需要更新对应Port的流表项，涉及新增、删除、更新
如果网关host的MAC地址改变，需要修改下一跳地址为网关IP的所有流表
如果主机host的MAC地址改变，需要修改下一跳地址为主机IP的所有流表




配置mininet
sudo mn --controller=remote,ip=192.168.8.254 --switch=ovsk,protocols=OpenFlow10 --topo single,2
h1 ifconfig h1-eth0 192.168.1.2 netmask 255.255.255.0 hw ether 00:00:00:00:00:01
h1 route add default gw 192.168.1.1

h2 ifconfig h2-eth0 192.168.2.2 netmask 255.255.255.0 hw ether 00:00:00:00:00:02
h2 route add default gw 192.168.2.1

配置控制器接口和路由
interface-add -i 192.168.1.1/24 of:0000000000000001/1 veth1
interface-add -i 192.168.2.1/24 of:0000000000000001/2 veth2

device-route-add of:0000000000000001 192.168.1.0/24 192.168.1.1
device-route-add of:0000000000000001 192.168.2.0/24 192.168.2.1

device-route-add of:0000000000000001 192.168.1.0/8 192.168.1.3
device-route-add of:0000000000000001 192.168.1.0/16 192.168.1.4
device-route-add of:0000000000000001 192.168.1.0/25 192.168.1.5


interface-remove of:0000000000000001/1 veth1
interface-remove of:0000000000000001/2 veth2




dpctl dump-flows
删除全部流表
dpctl del-flows SWITCH [FLOW]
增加流表
dpctl add-flow SWITCH FLOW
dpctl add-flow s1 in_port=2,actions=output:3




sudo mn --controller=remote,ip=192.168.8.254 --switch=ovsk,protocols=OpenFlow13 --topo single,2

注1：OpenFlow10不支持icmpv6_type
注2：OpenFlow13不支持dpctl dump-flows

mn>h1 tcpdump -i h1-eth0 -n &
mn>h1 ping h2
h1 ping h2 不通

配置接口地址和路由
onos>interface-add -i 192.168.1.1/24 of:0000000000000001/1 veth1
onos>interface-add -i 192.168.2.1/24 of:0000000000000001/2 veth2



测试VLAN(操作系统加载模块modprobe 8021q)

interface-add -v 2 -i 192.168.1.1/24 of:0000000000000001/1 veth1

h1 vconfig add h1-eth0 2
h1 ifconfig h1-eth0.2 192.168.1.2 netmask 255.255.255.0 hw ether 00:00:00:00:00:01
h1 route add default gw 192.168.1.1



OPENFLOW流表
NXST_FLOW reply (xid=0x4):
 cookie=0x100009465555a, duration=942.429s, table=0, n_packets=0, n_bytes=0, idle_age=942, priority=40000,dl_type=0x88cc actions=CONTROLLER:65535
 cookie=0x10000ea6f4b8e, duration=942.426s, table=0, n_packets=3, n_bytes=130, idle_age=106, priority=40000,arp actions=CONTROLLER:65535
 cookie=0x100001114b450, duration=942.44s, table=0, n_packets=0, n_bytes=0, idle_age=942, priority=40000,ipv6,dl_dst=a4:23:05:00:00:00 actions=CONTROLLER:65535
 cookie=0x10000eaa9d9e9, duration=942.429s, table=0, n_packets=4, n_bytes=404, idle_age=103, priority=40000,ip,dl_dst=a4:23:05:00:00:00 actions=CONTROLLER:65535
 cookie=0x2c000036c70a1e, duration=940.575s, table=0, n_packets=18, n_bytes=1764, idle_age=110, priority=40160,ip,in_port=2,nw_dst=192.168.1.2 actions=mod_dl_src:a4:23:05:00:00:00,mod_dl_dst:00:00:00:00:00:01,mod_vlan_vid:2,output:1
 cookie=0x2c00004f052ea7, duration=940.588s, table=0, n_packets=18, n_bytes=1836, idle_age=110, priority=40160,ip,in_port=1,nw_dst=192.168.2.2 actions=mod_dl_src:a4:23:05:00:00:00,mod_dl_dst:00:00:00:00:00:02,strip_vlan,output:2




onos流表结构网址:
https://wiki.onosproject.org/display/ONOS/Flow+Rules




onos的API开发网址:
http://api.onosproject.org/1.10.0/




https://www.sdnlab.com/sdn-guide/14881.html


    