#!/bin/bash
#########################################################
#			zabbix-agent一件安装配置脚本
# 使用说明：
# 	1、使用bazel build zabbix-agent 编译出manager.tar.gz包
#   2、进入manager/zabbix/script目录
#   3、执行命令：
#		安装：sh manager-zabbix.sh install $1 $2 (参数可选，server_ip, hostname）
#		卸载：sh manager-zabbix.sh uninstall
#########################################################
MGR_ROOT="/opt/manager"
ZBX_ROOT="$MGR_ROOT/zabbix"

PCRE_NAME="pcre2-10.23-2.el7.x86_64.rpm"
ZBX_NAME="zabbix-agent-6.0.14-release1.el7.x86_64.rpm"

# 自定义的数据采集配置
function _custom_config()
{
	echo "[INFO]custom config."
	cp $ZBX_ROOT/agentd/onos-userparameter.conf /etc/zabbix/zabbix_agentd.d/
}

function _set_selinux()
{
    echo "[INFO]:close selinux.."
    setenforce 0
    sed -i -e 's/SELINUX=enforcing/SELINUX=disabled/g' /etc/sysconfig/selinux
}

# 安装zabbix并以root启动
function _zabbix_agent_install()
{
	rpm -qa | grep "zabbix-agent"
	if [ $? -eq 0 ];then
		echo "[INFO]:zabbix agent has installed."
	else
		echo "[INFO]:start to install zabbix-agent"
		echo "[INFO]:check dependency..."
		rpm -qa | grep "pcre2"
		if [ $? -eq 0 ];then
			echo "[INFO]:pcre2 already installed."
			rpm -ih $ZBX_ROOT/pkgs/$ZBX_NAME
		else
			rpm -ih $ZBX_ROOT/pkgs/$PCRE_NAME $ZBX_ROOT/pkgs/$ZBX_NAME
		fi	
		if [ $? -ne 0 ];then
			echo "[ERROR]:install zabbix agent failed.exit"
			exit 1
		else echo "[INFO]:install zabbix agent success."
		fi
		_zabbix_agent_config "$1" "$2"
		_set_selinux
		_custom_config
	fi
}


function _zabbix_agent_config()
{
	# ubuntu环境下文件在：/lib/systemd/system/zabbix-agent.service
	echo "[INFO]:config zabbix"
	sed -i -e 's/User=zabbix/User=root/g' /usr/lib/systemd/system/zabbix-agent.service
	sed -i -e 's/Group=zabbix/Group=root/g' /usr/lib/systemd/system/zabbix-agent.service

	echo "[INFO]:reload daemon"
	systemctl daemon-reload

	echo "[INFO]:config zabbix_agentd.conf"
	# 配置zabbix server地址
	sed -i -e 's/# AllowRoot=0/AllowRoot=1/g' /etc/zabbix/zabbix_agentd.conf
	local zbx_server_ip="$1"
	if [ -z "$zbx_server_ip" ];then
		zbx_server_ip="127.0.0.1"
	fi
	sed -i -e 's/Server=127.0.0.1/Server='"$zbx_server_ip"'/g' /etc/zabbix/zabbix_agentd.conf
	sed -i -e 's/ServerActive=127.0.0.1/ServerActive='"$zbx_server_ip"'/g' /etc/zabbix/zabbix_agentd.conf
	local host_name="$2"
	if [ -z "$host_name" ];then
		host_name=$(hostname)
	fi
	sed -i -e 's/Hostname=Zabbix server/Hostname='"$host_name"'/g' /etc/zabbix/zabbix_agentd.conf
	echo "[INFO]:config zabbix finished."
}


function _zabbix_agent_uninstall()
{
	echo "[INFO]:start to uninstall zabbix-agent"
	# rpm -e $ZBX_ROOT/pkgs/$PCRE_NAME
	if [ $? -ne 0 ];then
		echo "[ERROR]:uninstall pkg: $PCRE_NAME failed."
		exit 1
	fi
	rpm -e ${ZBX_NAME%.*} --noscripts
	if [ $? -ne 0 ];then
		echo "[ERROR]:uninstall pkg: $ZBX_NAME failed."
	else
		echo "[INFO]:uninstall zabbix-agent success."
	fi
}

function _zabbix_start()
{
	systemctl start zabbix-agent.service
}

function _zabbix_stop()
{
	systemctl stop zabbix-agent.service
}

function _zabbix_restart()
{
	systemctl restart zabbix-agent.service
}

function _zabbix_status()
{
    systemctl status zabbix-agent.service
}

function _help()
{
    printf "%-30s\n" "Usage:"
    printf "\t%-30s\t\t %-100s\n" \
    "sh manager-zabbix.sh install" "install and start zabbix-agent,server ip and hostname can be configured optionally."
    printf "\t%-30s\t\t %-100s\n" \
	"sh manager-zabbix.sh uninstall" "uninstall and remove zabbix-agent packages"
	printf "\t%-30s\t\t %-100s\n" \
	"sh manager-zabbix.sh config" "config zabbix user custom collect item"
	printf "\t%-30s\t\t %-100s\n" \
	"sh manager-zabbix.sh start" "start zabbix-agentd"
	printf "\t%-30s\t\t %-100s\n" \
	"sh manager-zabbix.sh stop" "stop zabbix-agend"
	printf "\t%-30s\t\t %-100s\n" \
	"sh manager-zabbix.sh restart" "restart zabbix-agentd"
	printf "\t%-30s\t\t %-100s\n\n" \
	"sh manager-zabbix.sh help" "display this help"
}

# 入口
function main()
{
	case "$1" in
		"install")
			_zabbix_agent_install $2 $3
		;;
		"uninstall")
			_zabbix_agent_uninstall
		;;
		"config")
			_custom_config
		;;
		"start")
			_zabbix_start
		;;
		"stop")
			_zabbix_stop
		;;
		"restart")
			_zabbix_restart
		;;
        "status")
            _zabbix_status
        ;;
		"help")
			_help
		;;
		*)
			echo "unsupport operation: $1, Usage: sh manager-zabbix.sh help"
	esac
}

main "$@"
