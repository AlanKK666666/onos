#!/bin/bash

# 根据进程名称检测进程是否存在，参数：进程名称（onos,atomix）
function _process_check()
{
    process_status=$(ps -elf | grep -Ev "grep|$0" | grep -c "$1")
    if [ "$process_status" != 0 ];then
            echo '1'
    else
            echo '0'
    fi
}

# 进程状态，参数1：采集项参数（controllerstatus，atomixstatus）
function _process_status()
{
    case "$1" in
        "controllerstatus")
            _process_check "onos"
            ;;
        "atomixstatus")
            _process_check "atomix"
            ;;
        "mongoshakestatus")
            _process_check "mongoshake"
            ;;
        *)
            _process_check "$1"
    esac
}

# 脚本入口
function main()
{
    _process_status "$1"
}
main "$@"
