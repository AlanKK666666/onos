# 中心控制器管理模块

## 1、zabbix-agent
定义zabbix自定义监控项，监控项名称和格式见`./zabbix/agentd/onos-userparameter.conf`，  
该配置文件需要存放在zabbix配置目录`/etc/zabbix/zabbix_agentd.d`,由脚本`manager-zabbix.sh`完成该动作。

## 2、shell脚本
### 2.1 采集脚本
shell脚本位于`./script/`目录下，主要用于供zabbix-agent调用，onos-userparameter.conf中  
定义的的调用脚本为：seanet-cntlrdata-collect.sh，该脚本中会调用script目录下的其他脚本来实  
现不同的监控采集需求；

目前基本上onos的安装目录都在/opt目录下，所以这里的`./script`中的shell脚本和java工具包  
暂时需要放到指定目录下，否则监控不能正常运行，目录为：`/opt/zabbix-agent/script`。同  
样该动作也会由`manager-zabbix.sh`脚本完成。

### 2.2 安装脚本
安装脚本`manager-zabbix.sh`位于`./script/`目录下，执行`bazel build onos`命令编译  
后，会在`bazel-bin`目录下生成`manager.tar.gz`包，解压后可以进入目录找到对于脚本.  

执行命令`manager-zabbix.sh help`可以看到操作指南