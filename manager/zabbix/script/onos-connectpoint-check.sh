#!/bin/bash

# JDK路径，如果已配置了环境变量，则不需要配置该项
# JAVA_HOME=""

# JVM启动参数配置
JAVA_OPTS="-Xms256m -Xmx512m -Xmn256m"

MGR_ROOT="/opt/manager"
# 可执行jar包所在位置
JAR_FILE=$MGR_ROOT/zabbix/script/onos-echo-test.jar

# 默认的IP地址和端口
DEFAULT_IP="127.0.0.1"
DEFAULT_PORT=6643

# 端口收发包状态；参数1：ip，参数2：端口
function _connect_point_status()
{
    local ip=$1
    local port=$2
    if [ -z $1 ];then
        ip=$DEFAULT_IP
    fi
    if [ -z $2 ];then
        port=$DEFAULT_PORT
    fi
    java $JAVA_OPTS -jar $JAR_FILE $ip $port | sed -n '$p'
}

# 脚本入口；参数1：IP地址，参数2：端口
function main()
{
    _connect_point_status "$1" "$2"
}

main "$@"
