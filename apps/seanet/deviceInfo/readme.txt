用于测试POF协议性能

threads 客户端线程数
enablePacketIn 是否启用PacketIn
ip 控制器地址
port 控制器端口
topo 拓扑


配置参数
cfg set nnnmc.seanet.controller.pofperf.PofPerfApp threads 2
cfg set nnnmc.seanet.controller.pofperf.PofPerfApp ip 127.0.0.1
cfg set nnnmc.seanet.controller.pofperf.PofPerfApp port 6643
cfg set nnnmc.seanet.controller.pofperf.PofPerfApp topo single,2
cfg set nnnmc.seanet.controller.pofperf.PofPerfApp enablePacketIn false


读取参数
cfg get nnnmc.seanet.controller.pofperf.PofPerfApp threads
cfg get nnnmc.seanet.controller.pofperf.PofPerfApp ip
cfg get nnnmc.seanet.controller.pofperf.PofPerfApp port
cfg get nnnmc.seanet.controller.pofperf.PofPerfApp topo
cfg get nnnmc.seanet.controller.pofperf.PofPerfApp enablePacketIn

	
加载
app activate org.onosproject.pof
app activate org.onosproject.pof-perf

卸载
app deactivate org.onosproject.pof-perf


Topology.java:topo类型为“test”时的路由配置：

interface-add -m A4:23:05:00:10:00 -i 192.168.242.2/24 -i 2400:dd01:1037:242:192:168:242:2/64 pof:0000000000000005/1 veth242
interface-add -m A4:23:05:00:20:00 -i 192.168.11.1/24 -i 2400:dd01:1037:11:192:168:11:1/64 pof:0000000000000005/2 veth11

rib-add pof:0000000000000005 192.168.11.0/24 
rib-add pof:0000000000000005 2400:dd01:1037:11::0/64 
rib-add pof:0000000000000005 192.168.242.0/24 
rib-add pof:0000000000000005 2400:dd01:1037:242::0/64 

rib-add pof:0000000000000005 0.0.0.0/0 192.168.242.1
rib-add pof:0000000000000005 ::/0 2400:dd01:1037:242:192:168:242:1


interface-add -m A4:23:03:00:10:00 -i 192.168.240.1/24 -i 2400:dd01:1037:240:192:168:240:1/64 pof:0000000000000003/1 veth240
interface-add -m A4:23:03:00:20:00 -i 192.168.242.1/24 -i 2400:dd01:1037:242:192:168:242:1/64 pof:0000000000000003/2 veth242

rib-add pof:0000000000000003 192.168.242.0/24 
rib-add pof:0000000000000003 2400:dd01:1037:242::0/64 
rib-add pof:0000000000000003 192.168.240.0/24 
rib-add pof:0000000000000003 2400:dd01:1037:240::0/64 
rib-add pof:0000000000000003 192.168.11.0/24 192.168.242.2
rib-add pof:0000000000000003 2400:dd01:1037:11::0/64 2400:dd01:1037:242:192:168:242:2



//路由配置变更
//del
rib-del pof:0000000000000005 192.168.11.0/24 
rib-del pof:0000000000000005 0.0.0.0/0 192.168.242.1
rib-del pof:0000000000000003 192.168.242.0/24 192.168.242.2
rib-del pof:0000000000000003 192.168.11.0/24 192.168.242.2
rib-del pof:0000000000000003 192.168.240.0/24 

//add
rib-add pof:0000000000000005 192.168.11.0/24 
rib-add pof:0000000000000005 0.0.0.0/0 192.168.242.1
rib-add pof:0000000000000003 192.168.242.0/24 192.168.242.2
rib-add pof:0000000000000003 192.168.11.0/24 192.168.242.2
rib-add pof:0000000000000003 192.168.240.0/24 


//接口配置变更
//del
interface-remove pof:0000000000000005/1 veth242
interface-remove pof:0000000000000005/2 veth11
interface-remove pof:0000000000000003/1 veth240
interface-remove pof:0000000000000003/2 veth242

//add
interface-add -i 192.168.242.2/24 pof:0000000000000005/1 veth242
interface-add -i 192.168.11.1/24 pof:0000000000000005/2 veth11
interface-add -i 192.168.240.1/24 pof:0000000000000003/1 veth240
interface-add -i 192.168.242.1/24 pof:0000000000000003/2 veth242


//网关mac变更
//-m 修改mac
interface-add -m A0:23:05:01:00:00 -i 192.168.242.2/24 pof:0000000000000005/1 veth242
interface-add -m A1:23:05:01:00:00 -i 192.168.11.1/24 pof:0000000000000005/2 veth11
interface-add -m A2:23:05:01:00:00 -i 192.168.240.1/24 pof:0000000000000003/1 veth240
interface-add -m A3:23:05:01:00:00 -i 192.168.242.1/24 pof:0000000000000003/2 veth242

//支持vlan和qinq
//-v 设置vlanID
interface-add -v 5 -i 192.168.242.2/24 pof:0000000000000005/1 veth242
interface-add -v 3 -i 192.168.11.1/24 pof:0000000000000005/2 veth11
interface-add -v 3 -i 192.168.240.1/24 pof:0000000000000003/1 veth240
interface-add -v 5 -i 192.168.242.1/24 pof:0000000000000003/2 veth242

//修改vlanID = 4
interface-add -v 4 -i 192.168.242.2/24 pof:0000000000000005/1 veth242
interface-add -v 4 -i 192.168.11.1/24 pof:0000000000000005/2 veth11
interface-add -v 4 -i 192.168.240.1/24 pof:0000000000000003/1 veth240
interface-add -v 4 -i 192.168.242.1/24 pof:0000000000000003/2 veth242
