一、测试最大支持路由引擎数量 

bazel build //apps/seanet/dynamicRoutingTest:onos-apps-seanet-dynamicRoutingTest-oar

相关app的参数设置为：
cfg set nnnmc.seanet.kvmConf.KvmConf enabled true
cfg set nnnmc.seanet.controller.rib.DefaultPingService enablePing true

启动相关app：启动顺序为 pof api kvm init fib routing topo dynamicRoutingTest
然后启动交换机

DynamicRoutingTest应用的参数设置：VM数量，VM端口数，动态路由协议类型，拓扑类型；cfg set方式修改

交换机模拟器PofSwitchSimulator
参数DIRECT_PACKET_IN_FLAG = false

客户端运行Topology
"linear,2,0"

该测试例目前最多可支持254台交换机设备的接口和动态路由配置

1,2台交换机的配置接口信息和动态路由信息（加载DynamicRoutingTest的app测试，则无需手动配置接口和路由信息，app会自动分配）
interface-add -m A4:23:05:00:10:00 -i 192.168.242.2/24 -i 2400:dd01:1037:242:192:168:242:2/64 pof:0000000000000005/1 veth242
interface-add -m A4:23:05:00:20:00 -i 192.168.11.1/24 -i 2400:dd01:1037:11:192:168:11:1/64 pof:0000000000000005/2 veth11

interface-add -m A4:23:03:00:10:00 -i 192.168.240.1/24 -i 2400:dd01:1037:240:192:168:240:1/64 pof:0000000000000003/1 veth240
interface-add -m A4:23:03:00:20:00 -i 192.168.242.1/24 -i 2400:dd01:1037:242:192:168:242:1/64 pof:0000000000000003/2 veth242

dr-add pof:0000000000000005/1 ospfv2 area 0
dr-add pof:0000000000000005/2 ospfv2 area 0
dr-add pof:0000000000000003/1 ospfv2 area 0
dr-add pof:0000000000000003/2 ospfv2 area 0

2,kvm最低配置
public static final long VM_MEM_SIZE_KIB = 512L*1024L;
public static final int VM_MEM_CPU = 1;

3，查看控制器所在服务器上虚拟机信息：virsh list --all

4，查看控制器cli后台的interfaces、dr-list和rib-list信息

5，输入pingall指令，查看路由是否正常pingall resp

6,先停止测试app，再关交换机模拟器，为了在deactivate时删了之前的配置，便于重复测试;

二、路由协议收敛速度  
相关app的参数设置为：
cfg set nnnmc.seanet.kvmConf.KvmConf enabled true
cfg set nnnmc.seanet.controller.rib.DefaultPingService enablePing true

DynamicRoutingTest的参数TopologyType参数值设置为"ring"：
cfg set nnnmc.seanet.controller.dynamicRoutingTest.DynamicRoutingTest topologyType ring

1,对服务器上的kvm虚拟机操作：
virsh net-list
virsh net-destroy management
virsh net-undefine  management

virsh list

virsh shutdown routing-vm-2
virsh shutdown routing-vm-3

参见上一测试例步骤，测试中运行客户端Topology，输入“shutdown”指令关闭一台交换机，观察下发表项情况，完成测试。

"device pof:00000000000003ef added, assign vm 192.168.122.6 for this device".判断虚拟机和交换机的对应关系，可从控制器日志中搜索"assign"字段+vm的管理口IP，或"assign"字段+交换机的dpid。


测试前准备：重装完以后输入下面的指令，然后重启设备
sed -i '/DefaultLimitNOFILE/d' /etc/systemd/system.conf
echo "DefaultLimitNOFILE=65535" >> /etc/systemd/system.conf
sed -i '/DefaultLimitNPROC/d' /etc/systemd/system.conf
echo "DefaultLimitNPROC=65535" >> /etc/systemd/system.conf

sed -i '/root soft nofile/d' /etc/security/limits.conf
echo "root soft nofile 65535" >> /etc/security/limits.conf
sed -i '/root hard nofile/d' /etc/security/limits.conf
echo "root hard nofile 65535" >> /etc/security/limits.conf


ulimit -n


替换虚拟机的images文件：
virsh shutdown routing-vm-2
virsh undefine routing-vm-2
cd /home/libvirt/images/
rm -rf routing-vm-*
rm -rf basic.img
scp basic.img 192.168.101.19:/home/libvirt/images/




