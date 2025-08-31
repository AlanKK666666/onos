#!/bin/bash
#Check basic tools and install when needed.
#Install all components for local controller.


package_path="../packages"
software_path="../software"
onboot_file=/etc/rc.d/rc.local
source_file=/etc/profile
crontab_file=/etc/crontab
seanet=/opt/seanet
hca=onos-apps-seanet-hca-2.3.0.jar
watchdog=local_ctl_watchdog.sh



rpm_install()
{
	echo "# start rpm install..."
    rpm -ivh $package_path/*.rpm --force --nodeps
	echo "# 'rpm install' setting completed."
    
}


install_software()
{
	echo "# start install software..."
	file=/opt
	if [ ! -d "$file" ]; then
		mkdir $FILE
	fi
	
	
	if [ ! -d "$seanet" ]; then
		mkdir $seanet
	fi
	
	tar -zxf $software_path/jdk.tar -C /usr/local/
	echo "export JAVA_HOME=/usr/local/jdk/jdk-11.0.1" >> $source_file
	echo "export PATH=$JAVA_HOME/bin:$PATH" >> $source_file
	echo "export CLASSPATH=.:$JAVA_HOME/lib/dt.jar:$JAVA_HOME/lib/tools.jar" >> $source_file
	source $source_file
	
	cp $software_path/$hca $seanet/$hca
    tar -zxf $software_path/redis.tar.gz -C /usr/local/
	tar -zxf $software_path/webdis.tar.gz -C /usr/local/
	
	tar -zxf $software_path/core-ctl.tar.gz -C $seanet/
	tar -zxf $software_path/providers-pof.tar.gz -C $seanet/
	tar -zxf $software_path/core-cfg.tar.gz -C $seanet/
	tar -zxf $software_path/core-devices.tar.gz -C $seanet/
	
	cp  $watchdog $seanet/$watchdog
	
	source $source_file
	
	echo "# 'install software' setting completed."
}

start_software()
{
	echo "# start software..."
	nohup /usr/local/redis/bin/redis-server /usr/local/redis/redis.conf --protected-mode no &
	nohup /usr/local/webdis/webdis &
	nohup java -jar $seanet/$hca -CTLP 6645 -CTL 127.0.0.1 -CFG 127.0.0.1 -CLUP 6643 -CLU $1  > $seanet/hca.log 2>&1 & 
	
	nohup /opt/seanet/core-cfg/sbin/nginx &
	nohup /opt/seanet/core-ctl/sbin/nginx &
	nohup /opt/seanet/core-devices/sbin/nginx &
	nohup /opt/seanet/providers-pof/sbin/nginx &
	
	echo "# 'start software' setting completed."
}

set_onboot()
{
	echo "# start onboot..."
    echo "nohup /usr/local/redis/bin/redis-server /usr/local/redis/redis.conf --protected-mode no &" >> $onboot_file
	echo "nohup /usr/local/webdis/webdis &" >> $onboot_file
	echo "nohup java -jar $seanet/$hca -CTLP 6645 -CTL 127.0.0.1 -CFG 127.0.0.1 -CLUP 6643 -CLU $1  > $seanet/hca.log 2>&1 &" >> $onboot_file
	echo "nohup /opt/seanet/core-cfg/sbin/nginx &" >> $onboot_file
	echo "nohup /opt/seanet/core-ctl/sbin/nginx &" >> $onboot_file
	echo "nohup /opt/seanet/core-devices/sbin/nginx &" >> $onboot_file
	echo "nohup /opt/seanet/providers-pof/sbin/nginx &" >> $onboot_file
	
    chmod +x $onboot_file
    echo "# 'onboot start' setting completed."
}

set_watchdog()
{
	mv local_ctl_watchdog.sh $seanet
	local_ctl_watchdog_file=$seanet/local_ctl_watchdog.sh

    chmod 777 $seanet/local_ctl_watchdog.sh
	echo "*/15 * * * * ${local_ctl_watchdog_file}" >> $crontab_file
	echo 'set_crontab_local_ctl_watch_dog completed.'
}

rpm_install
install_software
start_software $1
set_watchdog
set_onboot $1
echo "############################################################"
echo "# Installation completed! #"
echo "############################################################"
