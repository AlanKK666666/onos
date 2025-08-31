#!/bin/bash

current_date=$(date +%Y%m%d%H%M%S)
pkg_name="onos.tar.gz"
base_dir="/opt/onos-deploy"
onos_path="$base_dir/onos-$current_date"
mkdir dir -p "$onos_path"

# 关闭已有进程
cd "$base_dir"
# TODO 备份原项目
mv -f "$base_dir/$pkg_name" "$onos_path/"
chmod 777 -R ./*
cd "$onos_path"
tar -zxf "$onos_path/$pkg_name" -C "$onos_path/" #--strip-components 1
onos_service=$(find "$onos_path" -type f -name "onos-service" -path "*/bin/*") #-exec
echo "onos_service:$onos_service"
sed -i "s/\r//" "$onos_service"
ps -ef | grep onos | grep -v grep |awk '{print $2}' | xargs kill -9
nohup bash "$onos_service" "start" >/dev/null 2>&1 &
