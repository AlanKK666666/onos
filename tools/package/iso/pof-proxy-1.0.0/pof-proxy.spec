Name:        pof-proxy
Version:     @RPM_VERSION
Release:     1
Summary:     %{name}
Vendor:      %{name}
Packager:    %{name}

Group:       Applications/Engineering
License:     %{name} License
Source:     %{name}-%{version}.tar.gz

BuildRoot: %{_tmppath}/%{name}-%{version}-build-rpm

%description
%{name}

AutoReqProv: no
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
/opt/seanet/zeromq
/opt/seanet/nginx
/etc/init.d/pof-proxy
/etc/systemd/system/pof-proxy.service

%post


add_ld=`cat /etc/ld.so.conf|grep zeromq|awk '{print $1}'` 
if [[ $add_ld = "" ]];then
	sed -i '$a\/opt/seanet/zeromq/lib' /etc/ld.so.conf
	/usr/sbin/ldconfig
fi

chmod 711 /etc/init.d/pof-proxy

systemctl daemon-reload
systemctl enable pof-proxy


echo pof-proxy successfully installed at /opt/seanet
echo execute "'"systemctl start pof-proxy.service"'" to start


%preun

# Check if pof-proxy is running; if it is, stop pof-proxy
[ -z "$(ps -ef | grep nginx | grep -v grep)" ] && echo "pof-proxy is not running." || (
 
    systemctl stop pof-proxy.service
	
    # Wait for ovs to stop up to 5 seconds
    for i in $(seq 1 5); do
      [ -z "$(ps -ef | grep nginx | grep -v grep)" ] && break
      sleep 1
    done
    [ -z "$(ps -ef | grep nginx | grep -v grep)" ] && echo 'Stopped pof-proxy service' || echo 'Failed to stop pof-proxy'
)

systemctl disable pof-proxy.service

%postun

rm -rf /opt/seanet/zeromq
rm -rf /opt/seanet/nginx

systemctl daemon-reload


%changelog
# TODO

