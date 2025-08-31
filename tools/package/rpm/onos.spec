###############################################################################
# Spec file for onos
################################################################################
# Configured to be built by user student or other non-root user
################################################################################

# 禁用jar包解压后重新打包
%define __jar_repack 0

%define NAME        onos


# 软件包名，必须和源码包的名称一致
Name: %{NAME}
Summary: SEANET center controller RPM package
Version: %{version}
Release: 1%{?dist}
License: GPL
URL: http://www.seanet.com
Group: Applications
Packager: SEANET onos controller manager

# BuildRoot: ~/rpmbuild/
Source0:%{NAME}.tar.gz

# %description 描述信息
%description
This is a onos RPM package, we will stop the old onos process and delete old
installed directory when you install this package. After successful installation
you can use the following commands to start, stop, restart the ONOS controller:
onos start      start onos controller
onos stop       stop onos controller
onos restart    restart onos controller
onos version    show onos version

# %prep 是在构建过程中执行的第一个脚本，在安装包期间不会执行此脚本
%prep

# 解压压缩包onos.tar.gz，解压后移动到onos-version目录中，该目录在BUILD目录下
%setup -c -q
mv onos-2.7.0 %{NAME}-%{Version}

# 将onos-version目录下的内容安装到/opt/onos
%install
mkdir -p %{buildroot}/opt/onos
cp -a %{NAME}-%{Version}/* %{buildroot}/opt/onos

%files
/opt/onos*

# %post 安装rpm包后执行的bash脚本
%post
\cp /opt/onos/init/onos.initd /usr/local/bin/onos
mkdir /opt/onos/config
cat <<EOF > /opt/onos/config/mongodb.json
{
"uri":"mongodb://admin:123456@127.0.0.1:27017/?replicaSet=MongoSet",
"dbname":"onos"
}
EOF

# %preun 卸载rpm包之前需要做的任务，比如停止服务等
# %postun 卸载rpm包后运行的脚本
%postun
rm -f /usr/local/bin/onos
rm -rf /opt/onos

# %clean 在rpm构建过程之后开始清理
%clean
rm -rf %{buildroot}
# %changelog 包含rpm及其包含的文件变更列表，最新的变更记录在本部分的顶部
