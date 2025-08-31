Name:        openvswitch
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
/usr/local
/usr/local/openvswitch
/etc/init.d/ovs
/etc/systemd/system/ovs.service

%post


chmod 711 /etc/init.d/ovs

#add link to /usr/local/bin/ovs-vsctl
/bin/ln -s /usr/local/bin/ovs-vsctl /usr/bin/ovs-vsctl

#install modules

/bin/cp -rf /usr/local/openvswitch/modules/openvswitch.ko /lib/modules/$(uname -r)/extra/
/bin/cp -rf /usr/local/openvswitch/modules/vport-geneve.ko /lib/modules/$(uname -r)/extra/
/bin/cp -rf /usr/local/openvswitch/modules/vport-gre.ko /lib/modules/$(uname -r)/extra/
/bin/cp -rf /usr/local/openvswitch/modules/vport-vxlan.ko /lib/modules/$(uname -r)/extra/
/bin/cp -rf /usr/local/openvswitch/modules/vport-lisp.ko /lib/modules/$(uname -r)/extra/
/bin/cp -rf /usr/local/openvswitch/modules/vport-stt.ko /lib/modules/$(uname -r)/extra/

echo "/lib/modules/$(uname -r)/extra/openvswitch.ko"|/sbin/weak-modules --add-modules 
/sbin/weak-modules --add-modules /lib/modules/$(uname -r)/extra/vport-geneve.ko
/sbin/weak-modules --add-modules /lib/modules/$(uname -r)/extra/vport-gre.ko
/sbin/weak-modules --add-modules /lib/modules/$(uname -r)/extra/vport-vxlan.ko
/sbin/weak-modules --add-modules /lib/modules/$(uname -r)/extra/vport-lisp.ko
/sbin/weak-modules --add-modules /lib/modules/$(uname -r)/extra/vport-stt.ko

[ ! -f /etc/depmod.d/openvswitch.conf ] && rm -rf /etc/depmod.d/openvswitch.conf
touch /etc/depmod.d/openvswitch.conf
chmod -R 777 /etc/depmod.d/openvswitch.conf
config_file="/etc/depmod.d/openvswitch.conf"
sudo touch /etc/depmod.d/openvswitch.conf
sudo chmod -R 777 /etc/depmod.d/openvswitch.conf
for module in /usr/local/openvswitch/modules/*.ko; do
	modname="$(basename ${module})"
	echo "override ${modname%.ko} * extra" >> "$config_file"
	echo "override ${modname%.ko} * weak-updates" >> "$config_file"
done

# Ensure that modprobe will find our modules.
for k in $(cd /lib/modules && /bin/ls); do
    [ -d "/lib/modules/$k/kernel/" ] && depmod -a "$k"
done
if [ -x "/sbin/weak-modules" ]; then
    for m in openvswitch vport-gre vport-stt vport-geneve \
             vport-lisp vport-vxlan; do
        echo "/lib/modules/$(uname -r)/extra/$m.ko"
    done | /sbin/weak-modules --add-modules
fi


#init db
mkdir -p /usr/local/etc/openvswitch
/usr/local/bin/ovsdb-tool create /usr/local/etc/openvswitch/conf.db /usr/local/share/openvswitch/vswitch.ovsschema
mkdir -p /usr/local/var/run/openvswitch



#init log files
mkdir -p /usr/local/var/log/openvswitch
touch /usr/local/var/log/openvswitch/ovsdb-server.log
touch /usr/local/var/log/openvswitch/ovs-vswitchd.log

systemctl daemon-reload
systemctl enable ovs


sed -i '/DefaultLimitNOFILE/d' /etc/systemd/system.conf
echo "DefaultLimitNOFILE=65535" >> /etc/systemd/system.conf
sed -i '/DefaultLimitNPROC/d' /etc/systemd/system.conf
echo "DefaultLimitNPROC=65535" >> /etc/systemd/system.conf

sed -i '/root soft nofile/d' /etc/security/limits.conf
echo "root soft nofile 65535" >> /etc/security/limits.conf
sed -i '/root hard nofile/d' /etc/security/limits.conf
echo "root hard nofile 65535" >> /etc/security/limits.conf


echo ovs successfully installed at /usr/local
echo execute "'"systemctl start ovs.service"'" to start


%preun
# Check if ovs is running; if it is, stop ovs
[ -z "$(ps -ef | grep ovs-vswitchd | grep -v grep)" ] && echo "ovs is not running." || (
	/usr/local/bin/ovs-dpctl del-dp ovs-system 
    systemctl stop ovs.service
	
    # Wait for ovs to stop up to 5 seconds
    for i in $(seq 1 5); do
      [ -z "$(ps -ef | grep ovs-vswitchd | grep -v grep)" ] && break
      sleep 1
    done
    [ -z "$(ps -ef | grep ovs-vswitchd | grep -v grep)" ] && echo 'Stopped ovs service' || echo 'Failed to stop ovs'
)

systemctl disable ovs.service

%postun

[ ! -z "$(lsmod | grep vport_geneve | grep -v grep)" ] && modprobe -r vport_geneve
[ ! -z "$(lsmod | grep vport_gre | grep -v grep)" ] && modprobe -r vport_gre
[ ! -z "$(lsmod | grep vport_vxlan | grep -v grep)" ] && modprobe -r vport_vxlan
[ ! -z "$(lsmod | grep vport_lisp | grep -v grep)" ] && modprobe -r vport_lisp
[ ! -z "$(lsmod | grep vport_stt | grep -v grep)" ] && modprobe -r vport_stt
[ ! -z "$(lsmod | grep openvswitch | grep -v grep)" ] && modprobe -r openvswitch

for k in $(cd /lib/modules && /bin/ls); do
    [ -d "/lib/modules/$k/kernel/" ] && depmod -a "$k"
done
if [ "$1" = 0 ]; then  # Erase, not upgrade
    if [ -x "/sbin/weak-modules" ]; then
        for m in openvswitch vport-gre vport-stt vport-geneve \
                 vport-lisp vport-vxlan; do
        echo "/lib/modules/$(uname -r)/extra/$m.ko"
    done | /sbin/weak-modules --remove-modules
    fi
fi

rm -rf /etc/depmod.d/openvswitch.conf
rm -rf /lib/modules/$(uname -r)/extra/vport-geneve.ko
rm -rf /lib/modules/$(uname -r)/extra/vport-gre.ko
rm -rf /lib/modules/$(uname -r)/extra/vport-vxlan.ko
rm -rf /lib/modules/$(uname -r)/extra/vport-lisp.ko
rm -rf /lib/modules/$(uname -r)/extra/vport-stt.ko
rm -rf /lib/modules/$(uname -r)/extra/openvswitch.ko


rm -rf /usr/local/etc/openvswitch
rm -rf /usr/local/var/run/openvswitch
rm -rf /usr/local/var/log/openvswitch

rm -rf /usr/local/openvswitch

rm -rf /usr/bin/ovs-vsctl

systemctl daemon-reload


%changelog
# TODO

