#!/bin/bash

log_file="/opt/logs/controller/onos/app/multicast/app.log"

receive_msg="receive msg"
heartbeat_timeout="timeout config"
send_heartbeat_time="last send heartbeat to"
no_available_pe="no availiable pe"
selectNodes_empty="selectNodes empty"
online="online"
multicast_success="multicast tree success"

seaId=""
grep_time=""
grep_receive_str=""

# init param
check_arguments() {
    case $# in
          1)
              seaId="$1"
              ;;
          2)
              grep_time="$1"
              seaId="$2"
              ;;
          3)
              log_file="$1"
              grep_time="$2"
              seaId="$3"
              ;;
          *)
              echo "Usage: check_and_assign_params [<log_file>] [<grep_time>] <seaId>"
              exit 1
              ;;
    esac
}

grep_msg() {
    grep_receive_str=$(cat "$log_file" | grep "$grep_time" | grep "$receive_msg" | grep "$seaId")
}


# 提取收消息记录
parse_logs() {
    echo "$seaId"

    grep "$seaId\|$online\|$selectNodes_empty" $log_file | grep "$grep_time" | awk '
    # 收到消息的记录
    /'"$receive_msg"'/{
        timestamp = $1 " " $2
        sub(/pof:0+/, "pof:", $7)
        device = $7
        msg = $11 #$NF
        receive_from = $14
        multicast_state = $16
        seq_num = $17
        # 打印结果
        print timestamp, device, "receive "  msg " from " receive_from " when " multicast_state seq_num
    }

    # 组播树时间
    /'"$multicast_success"'/{
        timestamp = $1 " " $2
        sub(/pof:0+/, "pof:", $7)
        device = $7
        time = $13
        # 打印结果
        print timestamp, device, "cost "  time " ms "
    }

    # 节点上下线
    /'"$online"'/{
        timestamp = $1 " " $2
        nodes_info = $7
        # 打印结果
        print timestamp, nodes_info
    }

    # 找不到小节点
    /'"$selectNodes_empty"'/{
        timestamp = $1 " " $2
        nodes_info = substr($0, index($0,$6))
        # 打印结果
        print timestamp, " WARN " nodes_info
    }

    # 找不到小节点
    /'"$no_available_pe"'/{
        timestamp = $1 " " $2
        thread = $6
        sub(/pof:0+/, "pof:", $10)
        device = $10
        seaId = $11
        # 打印结果
        print timestamp, thread, device, " ERROR no available pe " seaId
    }

    # 心跳超时记录
    /'"$heartbeat_timeout"'/{
        timestamp = $1 " " $2
        sub(/pof:0+/, "pof:", $7)
        device = $7
        down_stream = $11
        local_ip = $12
        downstream_state = $13
        update_time = $14 " " $15 " " $16 " " $17
        # 打印结果
        print timestamp, device, " ERROR " down_stream " timeout "  local_ip  " " downstream_state " " update_time
    }

    # 发送心跳记录
    /'"$send_heartbeat_time"'/{
        timestamp = $1 " " $2
        sub(/pof:0+/, "pof:", $7)
        device = $7
        upstream = $13
        send_time = $14
        # 打印结果
        print timestamp, device "WARN last send heartbeat to " upstream send_time
    }
    '
}

main() {
    check_arguments "$@"
    parse_logs "$@"
}

main "$@"

