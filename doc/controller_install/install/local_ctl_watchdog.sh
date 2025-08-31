#!/bin/sh
cd /opt/seanet

NGINX_NAME=`ps -ef | grep nginx | grep -v grep | awk '{print $8}'`

CORE_CTL="core-ctl"
CORE_DEVICE="core-devices"
PROVIDERS_POF="providers-pof"

num=0

for nginx_name in $NGINX_NAME
do
  {
    core_ctl_name=`echo ${nginx_name}|grep ${CORE_CTL}`
    core_devices_name=`echo ${nginx_name}|grep ${CORE_DEVICE}`
    providers_pof_name=`echo ${nginx_name}|grep ${PROVIDERS_POF}`
    if [ ${core_ctl_name}!="" ];then
      echo "${nginx_name} ${CORE_CTL} existed"
      ((num++))
    else
      if [ ${core_devices_name}!="" ];then
        ((num++))
        echo "${nginx_name} ${CORE_DEVICE} existed"
      else
        if [ ${providers_pof_name}!="" ];then
          ((num++))
          echo "${nginx_name} ${PROVIDERS_POF} existed"
        else
          echo "not find ${nginx_name}"
        fi
       fi
    fi
  }
done

HCA_NAME=`ps -ef | grep java | grep -v grep | awk '{print $8}'`
HCA="hca"

for java_name in $HCA_NAME
do
  {
    hca_name=`echo ${java_name}|grep ${HCA}`
    if [ ${hca_name}!="" ];then
      echo "${hca_name} ${HCA} existed"
      ((num++))
    else
      echo "not find ${hca_name}"
    fi
  }
done

echo "find nginx num is ${num}"

stop_local_ctl()
{
    ID=`ps -ef|grep nginx|grep -v grep|awk '{print $2}'`
    echo $ID
    for id in $ID
    do
    {
      kill -9 $id
      echo "kill $id"
    }
    done
	
	HCA_ID=`ps -ef|grep hca|grep -v grep|awk '{print $2}'`
    echo ${HCA_ID}
    for hca_id in ${HCA_ID}
    do
    {
      kill -9 ${hca_id}
      echo "kill ${hca_id}"
    }
    done
}

start_local_ctl()
{
    sleep 1

    echo 'start core-ctl'
    nohup ./core-ctl/sbin/nginx &
    sleep 1

    echo 'start core-devices'
    nohup ./core-devices/sbin/nginx &
    sleep 1

    echo 'start providers-pof'
    nohup ./providers-pof/sbin/nginx &

    sleep 3
	
	

    echo '************************'
    echo '*****ctl start!!!*******'
    echo '************************'
}

if [ $num != 3 ];then
    stop_local_ctl  
	start_local_ctl
fi




#mv local_ctl_watchdog.sh /opt/seanet
#cd /opt/seanet

#crontab_file=/etc/crontab
#local_ctl_watchdog_file=/opt/seanet/local_ctl_watchdog.sh
#set_crontab_local_ctl_watch_dog()
#{
    #chmod 777 /opt/seanet/local_ctl_watchdog.sh
	#echo "*/15 * * * * ${local_ctl_watchdog_file}" >> $crontab_file
	#echo 'set_crontab_local_ctl_watch_dog completed.'
#}

#set_crontab_local_ctl_watch_dog









