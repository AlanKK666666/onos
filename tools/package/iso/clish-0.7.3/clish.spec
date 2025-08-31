Name:        clish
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
/etc/clish
/usr/local/bin
/usr/local/lib


%post


hili_user_name="hiliadmin"
hili_passwd="admin12345"
hili_user=`cat /etc/passwd|grep $hili_user_name`
if [[ $hili_user == "" ]];then
    echo "# create new user account ($hili_user_name)..."
    useradd -s /usr/local/bin/clish -o -u 600 $hili_user_name
    echo $hili_user_name:$hili_passwd|chpasswd
fi

#loading library
echo "/usr/local/lib" >> /etc/ld.so.conf
/sbin/ldconfig

chmod 711 /usr/local/bin/clish
chmod 755 -R /etc/clish

#add permission
sed -i '/hiliadmin/d' /etc/sudoers
echo "hiliadmin ALL=NOPASSWD:/usr/local/bin/clish" >> /etc/sudoers
echo "hiliadmin ALL=NOPASSWD:/usr/sbin/shutdown -h now" >> /etc/sudoers
echo "hiliadmin ALL=NOPASSWD:/sbin/reboot" >> /etc/sudoers
echo "hiliadmin ALL=NOPASSWD:/usr/sbin/ifconfig" >> /etc/sudoers
echo "hiliadmin ALL=NOPASSWD:/usr/sbin/route" >> /etc/sudoers
echo "hiliadmin ALL=NOPASSWD:/etc/clish/ipset.sh" >> /etc/sudoers
echo "hiliadmin ALL=NOPASSWD:/etc/clish/ipclear.sh" >> /etc/sudoers
echo "hiliadmin ALL=NOPASSWD:/etc/clish/changepassword.sh" >> /etc/sudoers


echo "# clish installed."


%preun


%postun

hili_user_name="hiliadmin"
userdel -f $hili_user_name

\rm -rf /etc/clish
\rm -rf /usr/local/bin/clish
\rm -rf /usr/local/bin/tclish
\rm -rf /usr/local/lib/libclish*
\rm -rf /usr/local/lib/liblub*
\rm -rf /usr/local/lib/libtinyrl*
\rm -rf /usr/local/lib/libtinyxml*



%changelog
# TODO

