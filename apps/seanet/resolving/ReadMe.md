## 编译
> bazel build //apps/seanet/resolving:onos-apps-seanet-resolving-oar

## 卸载与部署
```shell
vim /etc/profile
---
export ONOS_ROOT=/home/seanet/Desktop/gitlab/controller
source $ONOS_ROOT/tools/dev/bash_profile
```
之后执行：
> onos-app 192.168.20.25 reinstall! org.onosproject.resolving bazel-bin/apps/seanet/resolving/onos-apps-seanet-resolving-oar.oar

## 注意点
在idea编辑器中，记得设为不自动导包为*，请将导包中的自动换为*的数量修改大一些。

Editor->java->Imports:
    Class count to use import with * 设大些
