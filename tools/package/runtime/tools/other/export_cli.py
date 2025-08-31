# -*- coding: utf-8 -*-

import re
import sys

import paramiko


def ssh_command(hostname, port, username, password):
    ssh = paramiko.SSHClient()
    ssh.set_missing_host_key_policy(paramiko.AutoAddPolicy())  # 自动添加主机名和主机密钥到本地HostKeys对象，并保存

    try:
        ssh.connect(hostname, port, username, password)
        stdin, stdout, stderr = ssh.exec_command("device-info-list")
        # print(stdout.read().decode())
        gen_deviceinfoadd_cli_str(stdout)
        if stderr.read().decode('utf-8'):
            print(f"Error: {stderr.read().decode('utf-8')}")

        stdin, stdout, stderr = ssh.exec_command("interfaces")
        gen_interfaceadd_cli_str(stdout)
        if stderr.read().decode('utf-8'):
            print(f"Error: {stderr.read().decode('utf-8')}")

        stdin, stdout, stderr = ssh.exec_command("rib-list")
        gen_ribadd_cli_str(stdout)
        if stderr.read().decode('utf-8'):
            print(f"Error: {stderr.read().decode('utf-8')}")

        stdin, stdout, stderr = ssh.exec_command("overlay-node-list")
        gen_overlaynodeadd_cli_str(stdout)
        if stderr.read().decode('utf-8'):
            print(f"Error: {stderr.read().decode('utf-8')}")

        stdin, stdout, stderr = ssh.exec_command("overlay-link-list")
        gen_overlaylinkadd_cli_str(stdout)
        if stderr.read().decode('utf-8'):
            print(f"Error: {stderr.read().decode('utf-8')}")

        stdin, stdout, stderr = ssh.exec_command("overlay-rib-list")
        gen_overlayribadd_cli_str(stdout)
        if stderr.read().decode('utf-8'):
            print(f"Error: {stderr.read().decode('utf-8')}")

        stdin, stdout, stderr = ssh.exec_command("cfg get")
        gen_cfgadd_cli_str(stdout)
        if stderr.read().decode('utf-8'):
            print(f"Error: {stderr.read().decode('utf-8')}")

    except paramiko.AuthenticationException:
        print("Authentication failed, please verify your credentials")
    except paramiko.SSHException as sshException:
        print(f"Unable to establish SSH connection: {sshException}")
    except paramiko.BadHostKeyException as badHostKeyException:
        print(f"Unable to verify server's host key: {badHostKeyException}")
    finally:
        ssh.close()


def gen_cfgadd_cli_str(stdout):
    current_class_name = ""
    # 提取OverlayLink块
    for i, line in enumerate(stdout, start=1):
        if line.strip().startswith('name='):
            pattern = r'(name|value|defaultValue)=(\S+)'
            matches = re.findall(pattern, line)
            result = {key: value for key, value in matches}
            cfg_key = result["name"]
            if str.endswith(cfg_key, ","):
                cfg_key = cfg_key[:-1]
            cfg_value = result["value"]
            if str.endswith(cfg_value, ","):
                cfg_value = cfg_value[:-1]
            cfg_default_value = result["defaultValue"]
            if str.endswith(cfg_default_value, ","):
                cfg_default_value = cfg_default_value[:-1]
            if cfg_value != cfg_default_value:
                command = f'cfg set {current_class_name} {cfg_key} {cfg_value}'
                print(command)
        else:
            current_class_name = line.strip()


def gen_overlayribadd_cli_str(stdout):
    # 当前TopologyId
    current_topology_id = None
    # 提取OverlayLink块
    for i, line in enumerate(stdout, start=1):
        # 检查是否是TopologyId的行
        # print(line)
        if line.startswith('TopologyId='):
            current_topology_id = int(line.split('=')[1].strip())
            # print("current_topology_id=" + str(current_topology_id))
            # 查找OverlayLink块
        else:
            parts = line.split()
            if len(parts) != 3:
                continue
            command = f'overlay-rib-add {current_topology_id} {parts[0]} {parts[1]} {parts[2]}'
            print(command)


def gen_overlaylinkadd_cli_str(stdout):
    overlay_link_pattern = re.compile(r'OverlayLink{(.*?)}', re.DOTALL)
    # 当前TopologyId
    current_topology_id = None
    # 提取OverlayLink块
    for i, line in enumerate(stdout, start=1):
        # 检查是否是TopologyId的行
        # print(line)
        if line.startswith('TopologyId ='):
            current_topology_id = int(line.split('=')[1].strip())
            # print("current_topology_id=" + str(current_topology_id))
            # 查找OverlayLink块
        overlay_link_matches = overlay_link_pattern.findall(line)
        for match in overlay_link_matches:
            # print(match)
            parts = str.split(match, ", ")
            if len(parts) < 5:
                continue
            command = f'overlay-link-add {current_topology_id} {parts[0]} {parts[1]} {parts[2]} {parts[3]} {parts[5][len("cost="):]}'
            print(command)


def gen_overlaynodeadd_cli_str(stdout):
    current_topology_id = None
    # 获取命令输出
    for i, line in enumerate(stdout, start=1):
        # line 是bytes类型，需要解码为字符串
        # print(f"{i}: {line.strip().decode('utf-8')}")
        # print(f"{i}: {line.strip()}")
        line_content = line.strip()
        if str.startswith(line_content, "TopologyId"):
            current_topology_id = int(line.split('=')[1].strip())
        elif str.startswith(line_content, "pof"):
            if current_topology_id is not None:
                command = f"overlay-node-add {current_topology_id} {line.strip()}"
                print(command)


def gen_ribadd_cli_str(stdout):
    # 获取命令输出
    for i, line in enumerate(stdout, start=1):
        # line 是bytes类型，需要解码为字符串
        # print(f"{i}: {line.strip().decode('utf-8')}")
        # print(f"{i}: {line.strip()}")
        line_content = line.strip()
        # print(f"{line_content}")
        parts = line_content.split()
        # for j, p in enumerate(parts):
        #     print(f"{j}={p}")
        if len(parts) < 4:
            continue
        if parts[3] != 'STATIC':
            continue
        command = f"rib-add {parts[0]} {parts[1]} {parts[2]}"
        print(command)


def gen_interfaceadd_cli_str(stdout):
    # 获取命令输出
    for i, line in enumerate(stdout, start=1):
        # line 是bytes类型，需要解码为字符串
        # print(f"{i}: {line.strip().decode('utf-8')}")
        # print(f"{i}: {line.strip()}")
        line_content = line.strip()
        # print(f"{line_content}")
        parts = line_content.split(' ')
        # for j, p in enumerate(parts):
        # print(f"{j}={p}")
        if len(parts) < 3:
            continue
        # 去掉最后一位
        intf_name = parts[0][:-1]
        deviceid_port = ""
        ips = ""
        mac = ""
        upBandwidth = -1
        downBandwidth = -1
        vlan = -1
        ispType_kv = ""
        for i, part in enumerate(parts, start=2):
            port_start_str = "port="
            if str.startswith(part, port_start_str):
                deviceid_port = part[len(port_start_str):]
            ips_start_str = "ips="
            if str.startswith(part, ips_start_str):
                ips = part[len(ips_start_str):]
                ips = ips.replace("[", "").replace("]", "")
            mac_start_str = "mac="
            if str.startswith(part, mac_start_str):
                mac = part[len(mac_start_str):]
            upBandwidth_start_str = "upBandwidth="
            if str.startswith(part, upBandwidth_start_str):
                upBandwidth = part[len(upBandwidth_start_str):]
            downBandwidth_start_str = "downBandwidth="
            if str.startswith(part, downBandwidth_start_str):
                downBandwidth = part[len(downBandwidth_start_str):]
            ispType_start_str = "ispType="
            if str.startswith(part, ispType_start_str):
                isptype_value = part[len(ispType_start_str):]
                if isptype_value != '0':
                    ispType_kv = "-it " + isptype_value
            vlan_start_str = "vlan="
            if str.startswith(part, vlan_start_str):
                vlan = part[len(vlan_start_str):]
        # interface-add -i 2001::1005:666/64 -m A4:23:05:00:1d:02  -it 1  pof:0000000000000002/0 veth0
        vlanValue = ""
        if vlan != -1:
            vlanValue = f"-v {vlan}"
        command = ""
        if upBandwidth != -1:
            command = f"interface-add -i {ips} -m {mac} {vlanValue}{ispType_kv} -uw {upBandwidth} -dw {downBandwidth} {deviceid_port} {intf_name}\n"
        else:
            command = f"interface-add -i {ips} -m {mac} {vlanValue}{ispType_kv} {deviceid_port} {intf_name}\n"
        # print("gen cli=")
        print(command.strip())


def gen_deviceinfoadd_cli_str(stdout):
    # 获取命令输出
    for i, line in enumerate(stdout, start=1):
        # line 是bytes类型，需要解码为字符串
        # print(f"{i}: {line.strip().decode('utf-8')}")
        # print(f"{i}: {line.strip()}")
        line_content = line.strip()
        # print(f"{line_content}")
        parts = line_content.split(' ')
        # for j, p in enumerate(parts):
        # print(f"{j}={p}")
        if len(parts) < 5:
            continue
        # up_bandwidth = int(parts[[i for i, s in enumerate(parts) if s.startswith('upBandwidth=')][0].split('=')[1])
        # nodeType处理
        node_type = 0
        match = re.search(r'nodeType=\[([^\]]+)\]', parts[1])
        if match:
            node_type_str = match.group(1)
            # print(node_type_str)  # 输出: LITTLE_NODE
            if node_type_str == "LITTLE_NODE":
                node_type = 1
        # upBandwidth提取
        up_bandwidth = 10240000
        match = re.search(r'upBandwidth=\[(\d+)\]', parts[2])
        if match:
            matched_str = match.group(1)
            # print(matched_str)
            up_bandwidth = int(matched_str)
        # downBandwidth提取
        downBandwidth = 10240000
        match = re.search(r'downBandwidth=\[(\d+)\]', parts[3])
        if match:
            matched_str = match.group(1)
            # print(matched_str)
            downBandwidth = int(matched_str)

        isp_type_value = ""
        match = re.search(r'ispType=\[([^\]]+)\]', parts[4])
        if match:
            isp_type_str = match.group(1)
            # print(isp_type_str)
            if isp_type_str == "CHINA_TELECOM":
                isp_type_value = 1
            if isp_type_str == "CHINA_MOBILE":
                isp_type_value = 2
            if isp_type_str == "CHINA_UNICOM":
                isp_type_value = 3

        # print(parts[4])
        province_value = ""
        match = re.search(r'province=\[([A-Z]{2}),', parts[4])
        if match:
            province_value = match.group(1)

        device_id = parts[0]
        command = f"device-info-add {device_id} {node_type} {up_bandwidth} {downBandwidth} {isp_type_value} {province_value}\n"
        # print("gen cli=")
        print(command.strip())


def main(argv):
    hostname = '127.0.0.1'
    if len(argv) != 2:  # 加1是因为sys.argv[0]是脚本名
        print("Usage: python export_cli.py onos-host-ip")
        print(f"now host ip is empty,using default ip={hostname}")
    else:
        hostname = argv[1]
        print(f"input host={hostname}")
    port = 8101
    username = 'onos'
    password = 'RockAndRoll666!'
    ssh_command(hostname, port, username, password)


if __name__ == "__main__":
    main(sys.argv)