#!/usr/bin/env python
# -*- coding:utf-8 -*-
# author:Chenhui Wang
# datetime:2024/01/11
# software:vscode/windows
import argparse
import re

def parse_argparse():
    parser = argparse.ArgumentParser(description="A Simple Analysis Tool for Multicast Logs")
    parser.add_argument("-v", "--version", type=str, nargs="?", const="Ver", help="Version of this software. No parameters required.")
    parser.add_argument("-p", "--path", type=str, nargs="?", const="/", help="The path to the file that needs to be parsed, with the default value being the current directory.")
    parser.add_argument("--type", type=str, help="Log type, now just for multicast.")
    parser.add_argument("-l", "--log", type=str, nargs="*", default=[], help="[Required] Files (one at least) that need to be parsed.")
    parser.add_argument("--dpid", type=str, help="Specify a specific dpid.")
    parser.add_argument("--seaid", type=str, help="Specify a specific seaid.")
    parser.add_argument("--time", type=str, help="Specify a specific time.")
    parser.add_argument("-b", "--begin", type=str, help="Begin time for Analysis.")
    parser.add_argument("-e", "--end", type=str, help="End time for Analysis.")
    parser.add_argument("--disable", type=str, nargs="*", default=[], help="Exclude logs with specific dpids or seaids.")
    parser.add_argument("--onlyError", type=str, nargs="?", const="Off", help="Only check error logs.")
    parser.add_argument("--checkSeq", type=str, nargs="?", const="Off", help="Not check seqNum.")
    args = parser.parse_args()
    return args

def show_version(flag=False):
    if flag:
        print("Add: When analyzing continuous logs, it is allowed to use the start and end sequence numbers")
        print("Add: Exclude logs with specific dpids or seaids using --disable")
        print("Add: Only check error logs using --onlyError")
        print("V1.0.4 by 2024.3.7 wangch")
        quit()

def timeToSeconds(time="00:00:00"):
    times = list(map(int, time.split(":")))
    return times[0]*3600 + times[1]*60 + times[2]

def set_color(status="NOT FOUND"):
    if status == "NOT FOUND": return "\033[031m"+status+"\033[0m"
    elif status == "SUCCESSFUL": return "\033[032m"+status+"\033[0m"
    return "\033[033m"+status+"\033[0m"


args = parse_argparse()
show_version(args.version)

lines = []
if args.log:
    files = ["app-{}.log".format(i) for i in range(int(args.log[0]),int(args.log[1])+1)] if args.type and args.type == "mcast" else args.log
    for file_name in files:
        file_path = (args.path.rstrip("/")+"/") if args.path else ""
        with open(file_path+file_name) as f: lines += f.readlines()
else:
    print("-l or --log is required. Use -h or --help for more info.")
    quit()


status_default = "NOT FOUND"
status_successful = "SUCCESSFUL"

# for printing error name
error_check = [{"status":[status_default], 
                "logs":[], 
                "print":"UNKNOW"}, 
               {"status":["SEND_JOIN"], 
                "logs":["littleNode not support join-direct"], 
                "print":"GNRS has LP NA residue"}, 
               {"status":[], 
                "logs":[], 
                "print":"No available LP"},
               {"status":[status_default], 
                "logs":["custominfo is invalid"], 
                "print":"Custominfo is invalid"}, 
               {"status":[status_default], 
                "logs":["!=this ip"], 
                "print":"Illegal dstIP or ExtAddr of Request msg"}, 
               {"status":["SEND_JOIN"], 
                "logs":["CostPerformance graft-indirect", "has no availbale pe"], 
                "print":"No more available LP"},
               {"status":[status_default], 
                "logs":["cannot find ip for isp"], 
                "print":"ISP error"},
               {"status":["SEND_JOIN"], 
                "logs":["littleNode not support when finalAddr:false, haveStream:true"], 
                "print":"LP DONOT register this SEAID"},
               {"status":[], 
                "logs":["RESEND retry JOIN", "RESEND retry GRAFT"], 
                "print":"Underlay network not working"},
               {"status":[],
                "logs":["Seq error"],
                "print":"No seq "},
               {"status":[],
                "logs":["Seq error"],
                "print":"Seq!=join seq"}]

stream_num = success_num = prune_num = 0
for i, line in enumerate(lines):
    if "receive msg REQUEST from [type=PORT, value=" in line:
        if "when Queried" in line:
            continue

        error_list = []
        note_list = []

        # get info
        main_thread = "NO_THREAD"
        words = re.sub('\s+', ' ', line).split(" ")
        date, time, thread, dpid, seaid = words[0], words[1], words[5], words[6], words[7]
        seq_num = -1
        if (args.dpid and dpid != args.dpid) or (args.seaid and seaid != args.seaid) or (args.time and time != args.time): continue
        if (args.begin and time < args.begin) or (args.end and time > args.end): continue
        if (args.disable and (dpid in args.disable or seaid in args.disable)): continue

            # Look back lines from the current index and find lines contains main_thread
        dup_flag = main_thread_flag = gnrs_flag = False
        for j, back_line in enumerate(lines[i-1::-1]):
            # main_thread
            if not main_thread_flag and "******************** device-id" in back_line and dpid in back_line:
                main_thread = re.sub('\s+', ' ', back_line).split(" ")[5]
                main_thread_flag = True

            # check if No available LP
            if not gnrs_flag and "cannot find littleNode from resolve" in back_line:
                error_list.append(error_check[2]["print"])
                gnrs_flag = True
            if not gnrs_flag and "e5a509d02a2b58fc29243b865c661c42ea7dae8e" in back_line:
                index = back_line.find("ips: [")
                ips = re.sub(r'\n', '', back_line[index+len("ips: ["):-2]) if index != -1 else ""
                ips = ips.split(", ")
                check_num = 0
                for check_line in lines[i-j:i-j+len(ips)]:
                    check_num += 1 if "cannot find deviceId" in check_line else 0
                if check_num == len(ips):
                    error_list.append(error_check[2]["print"])
                gnrs_flag = True

            if "SEAEP_GLB_QRY_REQ" in back_line and "lastSendTime: 0" in back_line:
                dup_flag = True
                break

            # end back check
            if main_thread_flag and gnrs_flag: break

        if dup_flag: continue

        # Look forward lines from the current index
        UP_TYPE_FLAG = 0
        URL = UPNODE = set_color(status_default)
        UP_IP = UP_STATUS = DOWN_IP = DOWN_STATUS = set_color(status_default)
        JOIN_ACK = GRAFT_OK = GRAFT_ACK = PRUNE = False
        PRUNE_TIME = set_color(status_default)
        hb_time = time
        for forward_line in lines[i+1:]:
            try:
                # upstream type
                if UP_TYPE_FLAG == 0:
                    # TODO
                    if "selectPEByBaseRoute" in forward_line:
                        UP_TYPE_FLAG = 1
                    elif "select source pe" in forward_line or "select sourcepe" in forward_line:
                        UP_TYPE_FLAG = 2

                # downstream state
                if GRAFT_ACK and main_thread in forward_line and "check state false, current multicast state:SUCCESSFUL, contains downStream:true" in forward_line:
                    if UP_TYPE_FLAG == 1:
                        DOWN_STATUS = status_successful
                        note_list.append("BaseRoute")
                    elif UP_TYPE_FLAG == 2:
                        DOWN_STATUS = status_successful
                        note_list.append("join to SrcPE")
                if GRAFT_ACK and main_thread in forward_line and "change downStream state to successful" in forward_line:
                    DOWN_STATUS = status_successful

                if dpid in forward_line and seaid in forward_line:
                    # get seq num
                    if "selectNodeInAllStrategy" in forward_line:
                        seq_num_match = re.search(r'seqNum:(\d+)\,', forward_line)
                        if seq_num_match:
                            seq_num = int(seq_num_match.group(1))
                        else:
                            seq_num = -1

                    # url
                    if "url:" in forward_line:
                        index = forward_line.find("url:")
                        if index != -1: URL = re.sub(r'\n', '', forward_line[index+len("url:"):]).split("#")[0]

                        index = forward_line.find("X-Live-Upstream-Node:")
                        if index != -1: UPNODE = re.sub(r'\n', '', forward_line[index+len("X-Live-Upstream-Node:"):]).split("#")[0]

                    # upstream state
                    if "update multicastState" in forward_line:
                        # print(forward_line)
                        index = forward_line.find("newState:")
                        if index != -1: UP_STATUS = re.sub(r'\n', '', forward_line[index+len("newState:"):])

                    # print(forward_line)
                    JOIN_ACK |= "JOIN_ACK" in forward_line

                    if "receive msg GRAFT_OK from" in forward_line:
                        seq_num_match = re.search(r'\(seqNum:(\d+)\)', forward_line)
                        if not args.checkSeq or seq_num_match:
                            seq_num_temp = int(seq_num_match.group(1))
                            if not args.checkSeq or ((seq_num_temp == seq_num) and (seq_num != -1)):
                                GRAFT_OK = True
                                index = forward_line.find("value='")
                                if index != -1: UP_IP = re.sub(r'\n', '', forward_line[index+len("value='"):-3])
                            else:
                                error_list.append(error_check[10]["print"])
                        else:
                            error_list.append(error_check[9]["print"])

                    if "receive msg GRAFT_ACK from" in forward_line:
                        GRAFT_ACK = True
                        index = forward_line.find("value='")
                        if index != -1: DOWN_IP = re.sub(r'\n', '', forward_line[index+len("value='"):-3])

                    # end forward check
                    if "receive msg PRUNE from" in forward_line:
                        PRUNE = True
                        PRUNE_TIME = " ".join(re.sub('\s+', ' ', forward_line).split(" ")[0:2])
                        prune_num += 1
                        break
                    if "MulticastHeartBeatTask.generatePruneMsg" in forward_line:
                        error_list.append("Time out!")
                        PRUNE_TIME = " ".join(re.sub('\s+', ' ', forward_line).split(" ")[0:2])
                        break
                    if "receive msg HEARTBEAT from [type=PORT" in forward_line:
                        hb_time = re.sub('\s+', ' ', forward_line).split(" ")[1]

                # timeout, no more check
                if timeToSeconds(re.sub('\s+', ' ', forward_line).split(" ")[1]) - timeToSeconds(hb_time) > 40:
                    break

                # error list
                error_list += [err["print"] for err in error_check if len(err["status"]) == 0 or UP_STATUS in err["status"]
                                            for log in err["logs"] if log in forward_line]

            except:
                continue


        stream_num += 1
        # success_num += int(UP_STATUS == DOWN_STATUS == status_successful)
        if GRAFT_OK and GRAFT_ACK:
            success_num += 1

        if not args.onlyError or (args.onlyError and not (UP_STATUS == DOWN_STATUS == status_successful)):
            print("\n********************")
            print("[{} {}] pull mcast stream, dpid: {} seaid: {}".format(date, time, dpid, seaid))
            print("URL: {}, UPNODE: {}".format(URL, UPNODE))
            print("SeqNum: {}".format(seq_num))
            print("upstream status: {}, ip: {}".format(set_color(UP_STATUS), UP_IP))
            print("downstream status: {}, ip: {}".format(set_color(DOWN_STATUS), DOWN_IP))
            print("join-ack: {}, graft-ok: {}, graft-ack: {}".format(JOIN_ACK, GRAFT_OK, GRAFT_ACK))
            print("[{}] prune: {}".format(PRUNE_TIME, PRUNE))
            for i, error in enumerate(error_list):
                print("\033[031mERROR\033[0m[{}]: {}".format(i, error))
            if len(note_list) != 0:
                print("[Note]: "+", ".join(note_list))

print("\n********************")
if stream_num == 0:
    percentage = 0.0
    print("total pull stream num: {}, no streams to evaluate success rate, success num: {}({:.1%}), prune num: {}".format(stream_num, success_num, percentage, prune_num))
else:
    print("total pull stream num: {}, success num: {}({:.1%}), prune num: {}".format(stream_num, success_num, float(success_num)/stream_num, prune_num))
