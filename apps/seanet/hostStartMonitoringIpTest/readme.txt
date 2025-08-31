一、测试最大支持主机数量
1.测试最大支持主机数量时，app的参数设置为：
启动init,fib,routing应用

cfg set nnnmc.seanet.controller.rib.DefaultPingService enablePing true

控制器后台配置
interface-add -m A4:23:05:00:50:00 -i 10.0.0.1/8  pof:0000000000000005/5 veth10

2.客户端参数设置
交换机模拟器PofSwitchSimulator参数DIRECT_PACKET_IN_FLAG = true；
testcase中HostsSupportedTest的main函数为主函数的jar包；
maven打包生成onos-apps-seanet-pof-perf-2.3.0.jar

3.运行客户端jar包（jar包参见文件夹）
java -jar onos-apps-seanet-pof-perf-2.3.0.jar 192.168.186.10 "test,1000"

控制器web页面查看记录的主机数量，或cli端输入：hosts -s查看主机数




二、最大支持探测主机数量
1,加载并启动启动init,fib,routing路由相关应用，以及StartMonitoringIpTestApp测试应用；

2,打开monitorHosts功能 ：cfg set org.onosproject.net.host.impl.HostManager monitorHosts true

3,控制器cli后台设置StartMonitoringIpTestApp的startMonitoringRecordEnabled参数值,false表示后台log日志不打印，true则加打印；

4,交换机模拟器PofSwitchSimulator中DIRECT_PACKET_IN_FLAG = true;

5,客户端运行testcase中HostsSupportedTest的main函数为主函数的jar包；

6,客户端模拟器上通过设置拓扑设置交换机和主机数量：DEFAULT_TOPO = "test,5000000";

7,输入arp,让主机发送arp请求，当测试app收到主机的arp请求后,发送对应主机的StartMonitoring；

8，根据抓包或者控制器日志查看探测结果；

9,再次测试需要deactivate测试app，调用stopMonitoring，避免影响后续测试
