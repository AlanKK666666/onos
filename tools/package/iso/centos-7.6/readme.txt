安装telnet server
rpm -ivh telnet-server-0.17-64.el7.x86_64.rpm


启动telnet server
firewall-cmd --add-service=telnet --zone=public --permanent
systemctl start telnet.socket



cd ~/onos_dev2/tools/package/iso/routingengine-1.0.0
./build-rpm.sh

cd ~/onos_dev2
bazel build pof-proxy-rpm
bazel build onos
bazel build rpm
bazel build iso

echo hello

