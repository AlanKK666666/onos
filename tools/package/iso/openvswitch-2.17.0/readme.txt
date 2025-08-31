https://www.openvswitch.org/releases/openvswitch-2.17.0.tar.gz

当增加vxlan端口是，如果携带local_ip选项，本地监听端口为 dst_port-1

diff '--exclude=*.Po' '--exclude=*.Plo' -urNa openvswitch-2.17.0 openvswitch-2.17.0_new >> ovs.patch



1.安装yum源
yum -y install epel-release

2.安装依赖包
yum -y install python34 python34-pip
yum --disablerepo=\* --enablerepo=iso install gcc gcc-c++ dos2unix automake autoconf libtool kernel-devel 

rm /lib/modules/3.10.0-957.1.3.el7.x86_64/build 
ln -s /usr/src/kernels/3.10.0-957.el7.x86_64 /lib/modules/3.10.0-957.1.3.el7.x86_64/build

3. 编译ovs

cd ovs-2.13.0
./boot.sh
./configure -with-linux=/lib/modules/$(uname -r)/build --prefix=/usr/local
make -j `nproc`
make install
make modules_install

mkdir /usr/local/openvswitch/modules
cp datapath/linux/*.ko /usr/local/openvswitch/modules/


ovs-vsctl add-br br0
ovs-vsctl add-port br0 vx0 -- set interface vx0 type=vxlan option:local_ip=192.168.8.100 option:remote_ip=192.168.8.1 options:dst_port=8001 options:key=100

ovs-vsctl show


ovs-vsctl del-port br0 vx0

ovs-vsctl del-br br0



ovs-dpctl show

lsmod | grep openvswitch

netstat -an|grep udp

 