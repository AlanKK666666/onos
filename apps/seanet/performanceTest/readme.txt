测试基于端口转发场景下的packet-out和flow-mod下发性能

测试最大支持记录流表（项）数量时，app的参数设置为：
cfg set nnnmc.seanet.controller.performanceTest.PerformanceTestApp recordFlowRulesEnabled true
cfg set nnnmc.seanet.controller.performanceTest.PerformanceTestApp numberOfFlowRules 5000

交换机模拟器PofSwitchSimulator
参数DIRECT_PACKET_IN_FLAG = true

客户端运行Topology
DEFAULT_TOPO = "linear,1,0"