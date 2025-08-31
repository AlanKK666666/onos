#!/bin/bash

# 接受两个参数：日志文件路径和过滤时间
DEFAULT_LOG_FILE="/opt/logs/controller/onos/app/multicast/app*.log"
COST_TIME="cost time:"
LOGFILE="${1:-$DEFAULT_LOG_FILE}"
FILTER_TIME="${2:-}"

extract_cost_times() {
    grep "$FILTER_TIME" $LOGFILE | grep -oP "$COST_TIME\K\d+ ms" | sed 's/ms$//'
}

calculate_max() {
    local max=0
    for value in $1; do
        if [ "$value" -gt "$max" ]; then
            max="$value"
        fi
    done
    echo "$max"
}

calculate_min() {
    local min=9999999
    for value in $1; do
        if [ "$value" -lt "$min" ]; then
            min="$value"
        fi
    done
    echo "$min"
}

calculate_average() {
    local total=0
    local count=0
    for value in $1; do
        total=$((total + value))
        count=$((count+1))
    done
    if [ "$count" -gt 0 ]; then
        echo $((total / count))
    else
        echo 0
    fi
}

calculate_median() {
    local sorted_values="$(echo "$1" | sort -n)"
    local num_values=$(echo "$sorted_values" | wc -w)
    local middle=$((num_values / 2))
    local median=0
    if [ $((num_values % 2)) -eq 0 ]; then
        median=$(echo "$sorted_values" | awk -v middle="$middle" 'NR == middle {print ($middle + $(middle + 1)) / 2}')
    else
        median=$(echo "$sorted_values" | awk -v middle="$middle" 'NR == middle + 1 {print $1}')
    fi
    echo "$median"
}

count_range() {
    local count=0
    for value in $1; do
        if [ "$value" -ge "$2" ] && [ "$value" -le "$3" ]; then
            count=$((count + 1))
        fi
    done
    echo "$count"
}

main() {
    local cost_times="$(extract_cost_times)"
    local num=$(echo "$cost_times" | wc -w)

    if [ -z "$cost_times" ]; then
        echo "No 'cost time' values found in the log file for the given filter time."
        exit 1
    fi

    local max=$(calculate_max "$cost_times")
    local min=$(calculate_min "$cost_times")
    local average=$(calculate_average "$cost_times")
#    local median=$(calculate_median "$cost_times")

    echo "数量: $num"
    echo "最大的cost time: $max ms"
    echo "最小的cost time: $min ms"
    echo "平均cost time: $average ms"
#    echo "中位数cost time: $median ms"

    local count_0_100=$(count_range "$cost_times" 0 100)
    local count_100_200=$(count_range "$cost_times" 100 200)
    local count_200_300=$(count_range "$cost_times" 200 300)
    local count_300_400=$(count_range "$cost_times" 300 400)
    local count_400_500=$(count_range "$cost_times" 400 500)
    local count_500_1000=$(count_range "$cost_times" 500 1000)
    local count_1000_2000=$(count_range "$cost_times" 1000 2000)
    local count_2000_3000=$(count_range "$cost_times" 2000 3000)
    local count_3000_4000=$(count_range "$cost_times" 3000 4000)
    local count_4000_5000=$(count_range "$cost_times" 4000 5000)
    local count_5000_6000=$(count_range "$cost_times" 5000 6000)
    local count_6000_7000=$(count_range "$cost_times" 6000 7000)

    echo ""
    echo "0-100 ms:   $count_0_100   $(echo "scale=2; ($count_0_100 * 100 / $num)" | bc)%"
    echo "100-200 ms: $count_100_200 $(echo "scale=2; ($count_100_200 * 100 / $num)" | bc)%"
    echo "200-300 ms: $count_200_300 $(echo "scale=2; ($count_200_300 * 100 / $num)" | bc)%"
    echo "300-400 ms: $count_300_400 $(echo "scale=2; ($count_300_400 * 100 / $num)" | bc)%"
    echo "400-500 ms: $count_400_500 $(echo "scale=2; ($count_400_500 * 100 / $num)" | bc)%"
    echo "500-1000 ms: $count_500_1000 $(echo "scale=2; ($count_500_1000 * 100 / $num)" | bc)%"
    echo "1000-2000 ms: $count_1000_2000 $(echo "scale=2; ($count_1000_2000 * 100 / $num)" | bc)%"
    echo "2000-3000 ms: $count_2000_3000 $(echo "scale=2; ($count_2000_3000 * 100 / $num)" | bc)%"
    echo "3000-4000 ms: $count_3000_4000 $(echo "scale=2; ($count_3000_4000 * 100 / $num)" | bc)%"
    echo "4000-5000 ms: $count_4000_5000 $(echo "scale=2; ($count_4000_5000 * 100 / $num)" | bc)%"
    echo "5000-6000 ms: $count_5000_6000 $(echo "scale=2; ($count_5000_6000 * 100 / $num)" | bc)%"
    echo "6000-7000 ms: $count_6000_7000 $(echo "scale=2; ($count_6000_7000 * 100 / $num)" | bc)%"
}

main
