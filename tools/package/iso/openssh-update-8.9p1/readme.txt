https://cdn.openbsd.org/pub/OpenBSD/OpenSSH/portable/openssh-8.9p1.tar.gz

下载源码 openssh-8.9p1.tar.gz
下载依赖
yum install zlib-devel
yum install openssl-devel

编译
./configure --prefix=/usr --sysconfdir=/etc/ssh --with-md5-passwords --with-tcp-wrappers --disable-etc-default-login
make




配置文件

1，备份旧可执行文件和配置文件
2，SSHD服务升级到8.9p1
3，SSH监听端口改为9022
4，静止Root登陆


openssl version -a
OpenSSL 1.0.2k-fips  26 Jan 2017
