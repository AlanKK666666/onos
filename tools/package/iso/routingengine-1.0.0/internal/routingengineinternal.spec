Name:        routingengineinternal
Version:     @RPM_VERSION
Release:     1
Summary:     %{name}
Vendor:      %{name}
Packager:    %{name}

Group:       Applications/Engineering
License:     %{name} License
Source:     %{name}-%{version}.tar.gz

BuildRoot: %{_tmppath}/%{name}-%{version}-build-rpm
AutoReqProv: no

%description
%{name}


%define _binaries_in_noarch_packages_terminate_build   0
%define __jar_repack 0
%define __os_install_post %{nil}


%prep
%setup -q

%install
mkdir -p %{buildroot}
cp -R * %{buildroot}

%clean
rm -rf %{buildroot}

%files
%defattr(-,root,root,-)
/etc/frr
/usr/bin/vtysh
/usr/bin/yanglint
/usr/bin/yangre
/usr/include/libyang
/usr/lib/frr
/usr/lib64/libyang1
/usr/lib64/pkgconfig
/usr/lib64/libyang.*
/usr/lib64/libcares*
/usr/lib64/libnetsnmp*
/usr/lib64/libsensors*
/usr/local/bin
/usr/local/include/fpm
/usr/local/include/frr
/usr/local/share/yang
/usr/local/network-scripts
/etc/init.d/FPMServer
/etc/systemd/system/FPMServer.service
/etc/init.d/RoutingEngineServer
/etc/systemd/system/RoutingEngineServer.service

%post

old_cfg="*.info;mail.none;authpriv.none;cron.none                \/var\/log\/messages"
new_cfg="*.err;mail.none;authpriv.none;cron.none                \/var\/log\/messages"
sed -i "s/$old_cfg/$new_cfg/g" /etc/rsyslog.conf

/bin/cp -rf /usr/local/network-scripts/* /etc/sysconfig/network-scripts/
systemctl restart network

groupadd -g 92 frr
groupadd -r -g 85 frrvty
useradd -u 92 -g 92 -M -r -G frrvty -s /sbin/nologin -c "FRR FRRouting suite" -d /var/run/frr frr

chmod 644 /etc/frr/90-routing-sysctl.conf
/bin/cp -rf /etc/frr/90-routing-sysctl.conf /etc/sysctl.d/
sysctl -p /etc/sysctl.d/90-routing-sysctl.conf

chown -R frr:frr /etc/frr
chown frr:frrvty /etc/frr/vtysh.conf
chmod 640 /etc/frr/*.conf 
chown frr:frr /etc/frr/daemons
chmod 755 /usr/lib/frr/*
chmod 755 /usr/bin/vtysh
chmod 644 /etc/frr/frr.service
/bin/cp -rf /etc/frr/frr.service /usr/lib/systemd/system/

systemctl daemon-reload
systemctl enable frr
systemctl start frr


chmod 755 /usr/local/bin/FPMServer
chmod 755 /etc/init.d/FPMServer
chmod 644 /etc/systemd/system/FPMServer.service
chmod 755 /etc/init.d/RoutingEngineServer
chmod 644 /etc/systemd/system/RoutingEngineServer.service



systemctl daemon-reload
systemctl enable FPMServer
systemctl start FPMServer
systemctl enable RoutingEngineServer
systemctl start RoutingEngineServer

echo "routingengineinternal successfully installed"


%preun


systemctl stop frr
systemctl disable frr

systemctl stop RoutingEngineServer
systemctl disable RoutingEngineServer
systemctl stop FPMServer
systemctl disable FPMServer

groupdel frrvty
userdel frr

%postun


systemctl daemon-reload


%changelog
# TODO

