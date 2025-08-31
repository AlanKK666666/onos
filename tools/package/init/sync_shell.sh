#!/bin/bash

source /etc/profile || true

set -e
set -o errexit
set -o pipefail

cd $(dirname $0)

logDir=/opt/logs/controller/controller_sync/
controllerConfigFile=/opt/ctl_config/public/config.json
mongoShakeConfFile=/opt/controller_sync/mongoshake.conf
mongoShakeConfigName=mongoshake.conf
src_db_name=onos
des_db_name=onos
src_mongo_uri=
des_mongo_uri=
collections=



displayhelp()
{
    echo 'usage: sync_shell.sh [cmd]'
    echo "cmd:"
    echo "  start     mongoshake"
    echo "  restart   kill and mongoshake"
    exit 0
}


log_error()
{
DATE_N=`date "+%Y-%m-%d %H:%M:%S"`
USER_N=`whoami`
echo -e "\033[41;37m ${DATE_N} ${USER_N} execute $0 [ERROR] $@ \033[0m"
}

program_exists() {
    local ret='0'
    command -v $1 >/dev/null 2>&1 || { local ret='1'; }
    if [ "$ret" -ne 0 ]; then
        return 1
    fi
    return 0
}
get_db_info() {
    src_db_name=$(cat "$controllerConfigFile"|jq -r ".system.mongodb.dbname")
    des_db_name=$(cat "$controllerConfigFile"|jq -r ".system.mongodb_bak.dbname")
    src_mongo_uri=$(cat "$controllerConfigFile"|jq -r ".system.mongodb.uri")
    des_mongo_uri=$(cat "$controllerConfigFile"|jq -r ".system.mongodb_bak.uri")
    collections=$(cat "$controllerConfigFile"|jq ".system.mongodb_bak.collections[]")
}



render_config()
{

  sed -i "s/^log\.dir.*\+=.*/log\.dir = \/opt\/logs\/controller\/controller_sync/" "$mongoShakeConfFile"
  sed -i "s/^log\.file.*\+=.*/log\.file = mongoshake\.log/" "$mongoShakeConfFile"
  sed -i "s/^sync_mode.*\+=.*/sync_mode = all/" "$mongoShakeConfFile"
  white_namespace=""
  echo $collections
  collections=${collections//\"/}
  echo $collections
  for collection in $collections
  do
#    echo $collection
    white_namespace=$white_namespace";"$src_db_name"\."$collection
  done
  echo $white_namespace
  sed -i "s/^filter\.namespace\.white.*\+=.*/filter\.namespace\.white = $white_namespace/" "$mongoShakeConfFile"
  src_mongo_uri_sed=$(echo $src_mongo_uri | sed 's#\/#\\\/#g')
  des_mongo_uri_sed=$(echo $des_mongo_uri | sed 's#\/#\\\/#g')
  sed -i "s|^mongo_urls.*\+=.*|mongo_urls = $src_mongo_uri_sed|" "$mongoShakeConfFile"
  sed -i "s|^tunnel\.address.*\+=.*|tunnel\.address = $des_mongo_uri_sed|" "$mongoShakeConfFile"
  if [ "$src_db_name" != "$des_db_name" ];then
    echo "open db transform src:$src_db_name to des:$des_db_name"
    sed -i "s|^transform\.namespace.*\+=.*|transform\.namespace = $src_db_name:$des_db_name|" "$mongoShakeConfFile"
  fi
}

[ $# -eq 0 ] && displayhelp && exit 0;
[ ! -d ${logDir} ] && mkdir -p ${logDir}

case "$1" in
    "help")
        displayhelp && exit 0 ;;
    "start")
        echo "start mongoshake..." ;;
    "restart")
        echo "restart mongoshake..."
        ;;
    "*") # exit abnormally
        echo "** unknown command: $1**"
        exit 1 ;;
esac



program_exists jq || { log_error "command jq  not exist." && exit 1; }
get_db_info


if [ ! -f $mongoShakeConfFile ]; then
    if [ -f $mongoShakeConfigName ]; then
        \cp -f $mongoShakeConfigName "$mongoShakeConfFile"
        render_config
        cat $mongoShakeConfFile
    else
        log_error $mongoShakeConfigName not exist.
        exit 0
    fi
fi

echo mongosh $src_mongo_uri --verbose --eval 'use mongoshake;' --eval 'db.dropDatabase();'
mongosh $src_mongo_uri --verbose --eval 'use mongoshake;' --eval 'db.dropDatabase();'
if [ $? -eq 0 ]; then
  echo "drop mongoshake ok."
  for collection in $collections
  do
    evalStr="db.getCollection(\"${collection}\").deleteMany({});"
    #      evalStr=${evalStr//\"/}
    echo $des_mongo_uri $des_db_name  $evalStr
    if [ -z "$des_mongo_uri" -o "$des_mongo_uri" == "null" ]; then
          log_error "des mongo uri is empty."
          exit 1
    else
          # 这个地方可能初始化没有库或者表这个操作是可能报错的
          # 这里不应该报错退出
          mongosh $des_mongo_uri --verbose --eval "use ${des_db_name};"  --eval $evalStr || true
    fi

    [ $? -eq 0 ] && echo "clean ${des_db_name}.${collection} ok."
  done
fi

# 删除一下pid防止重启失败

\rm -f /opt/logs/controller/controller_sync/mongoshake.pid || true

echo "start..."
./hypervisor --exec="./mongoshake -conf=$mongoShakeConfFile 1>> ${logDir}mongoshake.output 2>&1" 1>> ${logDir}hypervisor.output 2>&1
echo "done"