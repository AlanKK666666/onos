## 编译
> bazel build //apps/seanet/temp-flowrule:onos-apps-seanet-temp-flowrule-oar

## 卸载与部署
```shell
vim /etc/profile
---
export ONOS_ROOT=/home/seanet/Desktop/gitlab/controller
source $ONOS_ROOT/tools/dev/bash_profile
```
之后执行：
> onos-app 192.168.20.25 reinstall! org.onosproject.temp-flowrule bazel-bin/apps/seanet/temp-flowrule/onos-apps-seanet-temp-flowrule-oar.oar

## 配置项
示例
> pof:0000000000000002###192.168.3.7###2###192.168.8.3

配置示例
```shell
onos:cfg -s set nnnmc.seanet.tempflowrule.TempFlowruleApp pop2Pe pof:0000000000000002###192.168.3.7###2###192.168.8.3,pof:0000000000000003###192.168.3.8###3###192.168.8.4
```