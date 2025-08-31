#!/bin/bash

SCRIPT_PATH="/opt/onos/tools/app/multicast/stats.sh"
DEFAULT_SEAID_PATH="/home/hys/log/0705/808.log"
SEAID_PATH=${1:-$DEFAULT_SEAID_PATH}

# 读取seaId列表文件, 批量执行
while IFS= read -r str; do
    echo "$str"
    sh "$SCRIPT_PATH" "${@:2}" "$str"

done < "$SEAID_PATH"
