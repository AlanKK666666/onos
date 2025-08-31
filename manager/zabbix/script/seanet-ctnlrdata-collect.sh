#!/bin/bash


#######################################################################
#    控制器监控数据采集脚本
#    1、控制器6643端口收发echo包检查：onos-connectpoint-check.sh
#    2、控制器进程存活状态检查：onos-process-check.sh
#    3、控制器下行流量bps检查：onos-traffic-statistics.sh
########################################################################

MGR_ROOT="/opt/manager"


# 脚本入口
function main()
{ 
    case "$1" in
        "portconnstatus")
            /bin/bash $MGR_ROOT/zabbix/script/onos-connectpoint-check.sh
            ;;
        "controllerstatus")
            exec $MGR_ROOT/zabbix/script/onos-process-check.sh "controllerstatus"
            ;;
        "atomixstatus")
            exec $MGR_ROOT/zabbix/script/onos-process-check.sh "atomixstatus"
            ;;
        "toswflow")
            /bin/bash $MGR_ROOT/zabbix/script/onos-traffic-statistics.sh $2
            ;;
        "mongoshakestatus")
            exec $MGR_ROOT/zabbix/script/onos-process-check.sh "mongoshakestatus"
            ;;
        *)
            echo -1
            ;;
    esac
}

main "$@"
