测试PacketIn 和FlowMod的延迟，具体的延迟包含以下三个方面：
1、包到达交换机通过PacketIn发到控制器；
2、控制器下发flowmod给交换机；
3、包到达交换机匹配流量进行端口转发；
