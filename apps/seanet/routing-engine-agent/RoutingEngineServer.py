#coding=utf-8
from http.server import BaseHTTPRequestHandler
import cgi
import os
import shutil
import difflib
import time
import logging
from threading import Thread,Lock
#import netifaces
lock = Lock()

class   PostHandler(BaseHTTPRequestHandler):
    def do_POST(self):
        lock.acquire()
        try:
            # Parse the form data posted
            form = cgi.FieldStorage(
                fp=self.rfile,
                headers=self.headers,
                environ={'REQUEST_METHOD':'POST',
                'CONTENT_TYPE':self.headers['Content-Type'],
                }
            )

            # Begin the response
            self.send_response(200)
            self.end_headers()
            '''
            buf = 'Client: %s\n' % str(self.client_address)
            self.wfile.write(buf.encode('utf-8'))
            buf = 'User-agent: %s\n' % str(self.headers['user-agent'])
            self.wfile.write(buf.encode('utf-8'))
            buf = 'Path: %s\n' % self.path
            self.wfile.write(buf.encode('utf-8'))
            buf = 'Form data:\n'
            self.wfile.write(buf.encode('utf-8'))   
            '''
            # 2020.11.25

            for field in form.keys():
                field_item = form[field]
                filename = field_item.filename
                filevalue  = field_item.value
                filesize = len(filevalue)
                with open(filename,'wb') as f:
                    f.write(filevalue)
                #logger = logging.getLogger()
                #logger.setLevel(level = logging.INFO)
                #handler = logging.FileHandler("/home/jiaxh/server.log")
                #handler.setLevel(logging.INFO)
                #formatter = logging.Formatter('%(asctime)s - %(name)s - %(levelname)s - %(message)s')
                #handler.setFormatter(formatter)
                #logger.addHandler(handler)

                #logger.info(filename)
                #logger.removeHandler(handler)

                if filename == 'daemons':
                    shutil.copy(filename, '/etc/frr/' + filename)

                    for num in range(1, 20):
                        os.system('ip addr flush eth' + str(num))
                        os.system('ip link set eth' + str(num) + ' down')
                        os.system('ip link set eth' + str(num) + ' up')  

                    os.system('systemctl stop frr')
                    os.system('kill -9 `ps -ef|grep FPMServer|grep -v grep|awk \'{print \$2}\'`')
                    os.system('systemctl restart frr')

                elif filename == 'interface.conf':
                    clear_ip()                
                    shutil.copy(filename, '/etc/frr/' + filename)
                    with open(filename, 'r') as file:
                        for line in file.readlines():
                            name, params = line.rstrip('\n').split("=")
                            address, vlanId = params.split(",")
                            os.system('ip link set ' + name + ' address ' + address)
                            if vlanId != "-1":
                                vlanName = name + '.' + vlanId
                                os.system('ip link add link ' + name + ' name ' + vlanName + ' type vlan id ' + vlanId)
                                os.system('ip link set dev ' + vlanName + ' up')
                elif filename == 'shutdown.conf':
                    os.system('systemctl stop frr')
                    clear_ip()

                else:
                    name, suffix = filename.split(".")
                    if suffix == 'conf':
                        shutil.copy(filename, '/etc/frr/' + filename)
                
            return
        finally:
            lock.release()

def clear_ip():
    for num in range(1, 20):
        os.system('ip addr flush eth' + str(num))
        os.system('ip link set eth' + str(num) + ' down')
        os.system('ip link set eth' + str(num) + ' up')   

    vlan_interfaces = os.popen('ip addr | grep "UP" | grep "@" | cut -d "@" -f 1 | cut -d " " -f 2').readlines()
    for interface in vlan_interfaces:
        os.system('ip link set dev ' + interface + ' down')
        os.system('ip link delete ' + interface)


def StartServer():
        from http.server import HTTPServer
        server = HTTPServer(("",8081),PostHandler)
        server.serve_forever()
    
if __name__=='__main__':
        StartServer()