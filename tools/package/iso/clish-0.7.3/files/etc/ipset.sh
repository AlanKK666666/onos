#!/bin/bash
#set ip address and up to use now
#find setting document
if [ "$1" = "superroot" ]; then
	echo "[Enter the root mode success]"
	/bin/bash
else
	ethfile="/etc/sysconfig/network-scripts/ifcfg-$1"
	if [ ! -f "$ethfile" ]; then
		echo "[FAIL] : There is no ${ethfile}"
		echo "=================================================="
		echo "ifconfig"
		/usr/sbin/ifconfig
		echo "=================================================="
		echo "Port     $1     does't exist!"
		echo "Please check the network status above."
		echo "Input the COMPLETE and CORRECT port name after the command [ipset]."
		echo "[FAIL]"
	else
		echo "[RUNNING] :"
		#delete
		sed -i '/^BOOTPROTO/d' "${ethfile}"
		sed -i '/^PREFIX/d' "${ethfile}"
		sed -i '/^ONBOOT/d' "${ethfile}"
		sed -i '/^IPADDR/d' "${ethfile}"
		sed -i '/^NETMASK/d' "${ethfile}"
		sed -i '/^GATEWAY/d' "${ethfile}"
		#add
		echo "BOOTPROTO=static" >>${ethfile}
		echo "ONBOOT=yes" >>${ethfile}
		echo "IPADDR=$2" >>${ethfile}
		echo "NETMASK=$3" >>${ethfile}
		echo "GATEWAY=$4" >>${ethfile}
		#reply
		echo "==>${ethfile}<=="
		echo "==>BOOTPROTO=static"
		echo "==>ONBOOT=yes"
		echo "==>IPADDR=$2"
		echo "==>NETMASK=$3"
		echo "==>GATEWAY=$4"
		#up to use
		/usr/sbin/service network restart
		echo "[SUCCESS]"
	fi
fi