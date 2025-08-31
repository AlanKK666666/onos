#!/bin/bash

##################################
# 控制器6643端口流量统计
# 入参：
#     统计间隔时间，单位：秒
##################################

# 默认统计流量的端口
STATISTICS_PORT=6643


# 检查是否存在流量统计规则
function _check_rule_exist()
{
    iptables -C INPUT -p tcp --dport $STATISTICS_PORT &>/dev/null
    if [ $? -ne 0 ];then
        iptables  -A INPUT -p tcp --dport $STATISTICS_PORT
    fi
    iptables -C OUTPUT -p tcp --sport $STATISTICS_PORT &>/dev/null
    if [ $? -ne 0 ];then
        iptables  -A OUTPUT -p tcp --sport $STATISTICS_PORT
    fi
}

# 清空之前的计数统计
function _clear_counter()
{
    iptables -Z INPUT
    iptables -Z OUTPUT
}

# 移除统计规则
function _remove_statistics_rule() {
    iptables -D INPUT -p tcp --dport $STATISTICS_PORT
    iptables -D OUTPUT -p tcp --sport $STATISTICS_PORT

}

# 计算数据包速率，参数：统计数据包的时间间隔，如果没配置默认30s
function _calculate_pkt_bps()
{
    _check_rule_exist
    local interval=$1
    if [ -z "$interval" ];then
        interval=30
    fi
    # local pkt_out_count=$(iptables -L -v -n -x | grep -E "INPUT|OUTPUT|6643" | sed -n "4p" | awk '{print $1}')
    local pkt_out_bytes=$(iptables -L -v -n -x | grep -E "OUTPUT|6643" | sed -n "4p" | awk '{print $2}')
    local pkt_out_rate=$(expr $pkt_out_bytes \* 8 / $interval)
    echo $pkt_out_rate
    _clear_counter
}

# 入口程序; 入参：统计时间间隔
function main() {
    _calculate_pkt_bps "$1"
}

main "$@"
