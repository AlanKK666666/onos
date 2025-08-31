yum install -y git autoconf automake libtool make \
  readline-devel texinfo net-snmp-devel groff pkgconfig \
  json-c-devel pam-devel bison flex pytest c-ares-devel \
  python-devel systemd-devel python-sphinx libcap-devel

yum --disablerepo=\* --enablerepo=nexus install -y git autoconf automake libtool make \
  readline-devel texinfo net-snmp-devel groff pkgconfig \
  json-c-devel pam-devel bison flex pytest c-ares-devel \
  python-devel systemd-devel python-sphinx libcap-devel


yum install -y cmake
编译libyang

unzip libyang-1.0.225.zip
cd libyang-1.0.225
mkdir build; cd build
cmake -DENABLE_LYD_PRIV=ON -DCMAKE_INSTALL_PREFIX:PATH=/usr \
      -D CMAKE_BUILD_TYPE:String="Release" ..
make
sudo make install


编译frr

tar zxf frr-frr-7.5.tar.gz
cd frr-frr-7.5
./bootstrap.sh
./configure \
    --bindir=/usr/bin \
    --sbindir=/usr/lib/frr \
    --sysconfdir=/etc/frr \
    --libdir=/usr/lib/frr \
    --libexecdir=/usr/lib/frr \
    --localstatedir=/var/run/frr \
    --with-moduledir=/usr/lib/frr/modules \
    --enable-snmp=agentx \
    --enable-multipath=64 \
    --enable-user=frr \
    --enable-group=frr \
    --enable-vty-group=frrvty \
    --enable-systemd=yes \
    --disable-exampledir \
    --disable-ldpd \
    --enable-fpm

make
make check
sudo make install


拷贝到files中

export FRR_TARGET=/root/onos_dev2/tools/package/iso/routingengine-1.0.0/internal/files

mkdir -p ${FRR_TARGET}/usr/lib64/
mkdir -p ${FRR_TARGET}/usr/lib64/pkgconfig/
mkdir -p ${FRR_TARGET}/usr/include/
mkdir -p ${FRR_TARGET}/usr/bin/
/bin/cp -rf /usr/lib64/libyang.so.1.10.17 ${FRR_TARGET}/usr/lib64/
/bin/cp -rf /usr/lib64/libyang.so.1 ${FRR_TARGET}/usr/lib64/
/bin/cp -rf /usr/lib64/libyang.so ${FRR_TARGET}/usr/lib64/
/bin/cp -rf /usr/lib64/pkgconfig/libyang.pc ${FRR_TARGET}/usr/lib64/pkgconfig/
/bin/cp -rf /usr/lib64/pkgconfig/libpcre.pc ${FRR_TARGET}/usr/lib64/pkgconfig/


/bin/cp -rf /usr/include/libyang ${FRR_TARGET}/usr/include/
/bin/cp -rf /usr/bin/yanglint ${FRR_TARGET}/usr/bin/
/bin/cp -rf /usr/bin/yangre ${FRR_TARGET}/usr/bin/
/bin/cp -rf /usr/lib64/libyang1 ${FRR_TARGET}/usr/lib64/
/bin/cp -rf /usr/lib64/libcares.so ${FRR_TARGET}/usr/lib64/
/bin/cp -rf /usr/lib64/libcares.so.2.1.0 ${FRR_TARGET}/usr/lib64/
/bin/cp -rf /usr/lib64/libnetsnmphelpers.so  ${FRR_TARGET}/usr/lib64/
/bin/cp -rf /usr/lib64/libnetsnmphelpers.so.31.0.2 ${FRR_TARGET}/usr/lib64/
/bin/cp -rf /usr/lib64/libnetsnmpmibs.so ${FRR_TARGET}/usr/lib64/
/bin/cp -rf /usr/lib64/libnetsnmpmibs.so.31.0.2 ${FRR_TARGET}/usr/lib64/
/bin/cp -rf /usr/lib64/libnetsnmptrapd.so ${FRR_TARGET}/usr/lib64/
/bin/cp -rf /usr/lib64/libnetsnmptrapd.so.31.0.2 ${FRR_TARGET}/usr/lib64/
/bin/cp -rf /usr/lib64/libnetsnmpagent.so ${FRR_TARGET}/usr/lib64/
/bin/cp -rf /usr/lib64/libnetsnmpagent.so.31.0.2 ${FRR_TARGET}/usr/lib64/
/bin/cp -rf /usr/lib64/libnetsnmp.so ${FRR_TARGET}/usr/lib64/
/bin/cp -rf /usr/lib64/libnetsnmp.so.31.0.2 ${FRR_TARGET}/usr/lib64/
/bin/cp -rf /usr/lib64/libsensors.so ${FRR_TARGET}/usr/lib64/
/bin/cp -rf /usr/lib64/libsensors.so.4 ${FRR_TARGET}/usr/lib64/
/bin/cp -rf /usr/lib64/libsensors.so.4.4.0 ${FRR_TARGET}/usr/lib64/

mkdir -p ${FRR_TARGET}/usr/lib/
mkdir -p ${FRR_TARGET}/usr/local/include/

/bin/cp -rf /usr/lib/frr ${FRR_TARGET}/usr/lib/
/bin/cp -rf /usr/bin/vtysh ${FRR_TARGET}/usr/bin/
/bin/cp -rf /usr/local/share/yang ${FRR_TARGET}/usr/local/share/
/bin/cp -rf /usr/local/include/frr ${FRR_TARGET}/usr/local/include/


制作内部RPM包
./build-rpm.sh

安装制作RPM的工具

mkdir /media/cdrom/
mount /dev/cdrom /media/cdrom/
yum --disablerepo=\* --enablerepo=c7-media install wget createrepo mkisofs isomd5sum rsync syslinux squashfs-tools pykickstart rpm-build dos2unix
yum install libcurl-devel

获得rpm包依赖关系
rpm -qpR /media/CentOS-7.6/Packages/zlib-1.2.7-18.el7.x86_64.rpm

qemu-img create -f qcow2 -o preallocation=metadata basic.img 2G

安装512MB内存虚拟机

命令控制台开启方法
systemctl start getty@ttyS0
systemctl enable getty@ttyS0
echo ttyS0 >> /etc/securetty

检查制作完成情况
1，查看FRR是否在运行
2，查看FPMServer是否在运行
3，查看RoutingEngineServer.py是否在运行
4，查看console是否打开
 
tar czf basic.img.tar.gz basic.img 