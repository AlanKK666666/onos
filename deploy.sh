#!/bin/bash

CURRENT_DIR=$(cd $(dirname $0); pwd)

# 编译app的名字 e.g. //apps/seanet/multipartRequest:onos-apps-seanet-multipartRequest-oar
build_appName=$1
# onos 运行的服务器地址
server_addr=$2
# install 或 reinstall
install_type=$3
BAZEL_BIN="./bazel-bin"
BAZEL_OUT="./bazel-out/k8-fastbuild/bin"
tar_suffix=".tar.gz"
target_out_file=""

current_date=$(date +%Y%m%d%H%M%S)

# onos-app路径
onos_app_file=$CURRENT_DIR/tools/package/runtime/bin/onos-app
# 编译后 oar 的地址。部署时，Jenkins 会上传包到该目录下
target_path=$CURRENT_DIR/target

function publish() {
  bash "$onos_app_file" "$server_addr" "$install_type!" "$target_out_file"
}

if [ "$build_appName" == "onos" ]; then
  target_out_file="$target_path/$build_appName$tar_suffix"
  #  全量发布
  echo "全量发布:$target_out_file"
else
  name_array=(${build_appName//:/ })
  app_path=${name_array[0]:2}
  app_name=${name_array[1]}

  target_out_file="$target_path/$app_name.oar"
  echo "将部署的app: $target_out_file"
  # onos-app 192.168.233.131 install! target/foo-app-1.0-SNAPSHOT.oar
  # 创建jar的软链接 解决jar: command not found的问题
  # ln -s -f /usr/bin/jar $JAVA_HOME/bin/jar
  publish
  status=$?
  readonly max_tries=3
  count=0
  #  bash "$onos_app_file" "$server_addr" "$install_type" "$target_out_file"
  # 失败重试三次
  while [ $status -ne 0 ]; do
    if [ ${count} -ge ${max_tries} ]; then
      break
    fi
    count=$(($count + 1))
    echo "publish failed. retry the ${count} time."
    publish
    status=$?
  done
  echo
  exit $status
fi
