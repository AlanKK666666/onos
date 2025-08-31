
带内pktout方式查询解析!!!!(P4)

1)收到pktin的包判断tableid是否为ID解析表(table35),如果是,则进一步解包判断是否为seadp包(0x92),如果是则封装ipv6的udp报文去全局解析查询,
  pktgoto形式goto至table0,offset设为0,重走pipeline,
  udp报文源ip为收到该pktin报文的端口所在的设备上的任一个intf的ipv6地址,源端口和目的端口以及解析的ipv6地址都是通过应用上setting配置获得;
  
  封装的查询解析的ipv6的udp报文时,一定要计算checksum;
     
2)保存pktin携带的seadp报文,以及deviceid,inport,timestamp等信息;(TODO)
     
3)提前下发UDP表(table11)的表项为,目的端口为配置的local_udp_dst_port端口号,则pktin.用于处理解析响应的报文;

4)收到pktin的包判断tableid是否为UDP表(table11),如果是,则获取seaid对应的na地址放入flowmetadata中,下发ID解析表(table35)的表项,
    指令块为依据flowmetadata写入packetmetadata中ext-na位置;判断direct-fib，为1跳转goto OFIB Step1表，否则goto至FIB表,匹配域为目的seaid;

5)下发表项后随即将1)中收到的seadp报文pktgoto形式goto至table0,offset设为0,重走pipeline;


另外:
1)seadp报文的seaid是变长的,且一个seaid可对应多个na;暂时仅支持一个,dst seaid长度为20byte;(TODO)
2)解包封包考虑字节序问题




    