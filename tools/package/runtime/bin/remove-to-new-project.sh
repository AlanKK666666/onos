#!/bin/bash

Usage()
{
  echo "Usage: $0 <onosPath> <onosTarPath> [true | false]"
  echo "onosPath: the old onos path."
  echo "onosTarPath: the new onos tar file."
  echo "the boolean param: default false. true means reExecute config.sh to get config from controller."
  exit 1
}

if [[ $# -lt 2 ]] || [[ $1 = "--help" ]] || [[ $1 = "-h" ]]; then
  Usage
  exit 1
fi

#CURRENT_DIR=$(cd $(dirname "$0"); pwd)
CURRENT_FILE=$(basename "$0")
CURRENT_DATE=$(date +%Y%m%d%H%M%S)
ACTIVE_FILE=active
# shellcheck disable=SC2125
CONFIG_FILE=/config/*.json
GET_CONFIG_SHELL=/bin/config.sh
ONOS_PATH=$(cd "${1:=/opt/onos}" || exit; pwd)
new_tar_path=${2:=/opt/onos.tar.gz}
get_config=${3:=false}

echo "$ONOS_PATH"
#ONOS_PATH=$(dirname "$CURRENT_DIR")
ONOS_BACK_PATH="$ONOS_PATH-$CURRENT_DATE"

# 先找到active文件
active_app_paths=$(find "$ONOS_PATH/apps" -type f -name "$ACTIVE_FILE")  #-printf "%P\n"
# 再次获取network-cfg.json
if [ "$get_config" == "true" ]; then
  curl "https://127.0.0.1/" -k
fi
if [ $? -eq 0 ] && [ "$get_config" == "true" ]; then
  echo "start to get onos netConfig."
  bash "$ONOS_PATH$GET_CONFIG_SHELL" || true
fi
# 关掉之前onos进程
systemctl stop onos || true
ps -ef | grep "onos" | grep -v grep | grep -v "$CURRENT_FILE"
if [ $? -eq 0 ]; then
  ps -ef | grep "onos" | grep -v grep | grep -v "$CURRENT_FILE" |awk '{print $2}' | xargs kill -9
fi

echo "start to backup old onos."
mv "$ONOS_PATH" "$ONOS_BACK_PATH"
mkdir -p "$ONOS_PATH"

echo "start to unpack $new_tar_path."
tar -zxf "$new_tar_path" --strip-components 1 -C "$ONOS_PATH"

echo "start to touch active file."
for i in $active_app_paths ; do
  echo "$i"
  if [ ! -f "$i" ]; then
      touch "$i"
  fi
done

if [ -f "$ONOS_BACK_PATH$CONFIG_FILE" ]; then
  mkdir -p "$ONOS_PATH/config"
  echo "start to copy $CONFIG_FILE."
  cp -f "$ONOS_BACK_PATH$CONFIG_FILE" "$ONOS_PATH/config/"
fi