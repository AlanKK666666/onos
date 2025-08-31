Name:        openssh-update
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
/root/%{name}-%{version}


%post

#backup
if [ ! -f /usr/bin/scp.old ];then
	\cp -f /usr/bin/scp /usr/bin/scp.old
fi
if [ ! -f /usr/bin/sftp.old ];then
	\cp -f /usr/bin/sftp /usr/bin/sftp.old
fi
if [ ! -f /usr/bin/ssh.old ];then
	\cp -f /usr/bin/ssh /usr/bin/ssh.old
fi
if [ ! -f /usr/bin/ssh-add.old ];then
	\cp -f /usr/bin/ssh-add /usr/bin/ssh-add.old
fi
if [ ! -f /usr/bin/ssh-agent.old ];then
	\cp -f /usr/bin/ssh-agent /usr/bin/ssh-agent.old
fi
if [ ! -f /usr/sbin/sshd.old ];then
	\cp -f /usr/sbin/sshd /usr/sbin/sshd.old
fi
if [ ! -f /usr/libexec/openssh/sftp-server.old ];then
	\cp -f /usr/libexec/openssh/sftp-server /usr/libexec/openssh/sftp-server.old
fi
if [ ! -f /etc/ssh/sshd_config.old ];then
	\cp -f /etc/ssh/sshd_config /etc/ssh/sshd_config.old
fi
if [ ! -f /usr/lib/systemd/system/sshd.service.old ];then
	\cp -f /usr/lib/systemd/system/sshd.service /usr/lib/systemd/system/sshd.service.old
fi

SRC=/root/%{name}-%{version}
chmod 755 $SRC/*
\cp -f $SRC/scp /usr/bin/
\cp -f $SRC/sftp /usr/bin/
\cp -f $SRC/ssh /usr/bin/
\cp -f $SRC/ssh-add /usr/bin/
\cp -f $SRC/ssh-agent /usr/bin/
\cp -f $SRC/sshd /usr/sbin/
\cp -f $SRC/sftp-server /usr/libexec/openssh/
echo "Authorized only. All activity will be monitored and reported" > /etc/ssh_banner
\cp -f $SRC/sshd_config /etc/ssh/
\cp -f $SRC/sshd.service /usr/lib/systemd/system/

[ ! -f /etc/ssh/ssh_host_rsa_key ] && ssh-keygen -q -t rsa  -f /etc/ssh/ssh_host_rsa_key -N "" -C "" < /dev/null > /dev/null 2> /dev/null
[ ! -f /etc/ssh/ssh_host_dsa_key ] && ssh-keygen -q -t dsa  -f /etc/ssh/ssh_host_dsa_key -N "" -C "" < /dev/null > /dev/null 2> /dev/null
[ ! -f /etc/ssh/ssh_host_ecdsa_key ] && ssh-keygen -q -t ecdsa -b 521  -f /etc/ssh/ssh_host_ecdsa_key -N "" -C "" < /dev/null > /dev/null 2> /dev/null
[ ! -f /etc/ssh/ssh_host_ed25519_key ] && ssh-keygen -q -t ed25519  -f /etc/ssh/ssh_host_ed25519_key -N "" -C "" < /dev/null > /dev/null 2> /dev/null
chmod 600 /etc/ssh/ssh_host_*_key
systemctl daemon-reload
systemctl enable sshd.service
systemctl restart sshd.service
echo "#sshd has been updated to openssh-8.9p1"


%preun
# Check if sshd is running; if it is, stop sshd
systemctl stop sshd.service


%postun

rm -rf /root/%{name}-%{version}
if [ -f /usr/bin/scp.old ];then
	\cp -f /usr/bin/scp.old /usr/bin/scp
fi
if [ -f /usr/bin/sftp.old ];then
	\cp -f /usr/bin/sftp.old /usr/bin/sftp
fi
if [ -f /usr/bin/ssh-add.old ];then
	\cp -f /usr/bin/ssh-add.old /usr/bin/ssh-add
fi
if [ -f /usr/bin/ssh.old ];then
	\cp -f /usr/bin/ssh.old /usr/bin/ssh
fi
if [ -f /usr/bin/ssh-agent.old ];then
	\cp -f /usr/bin/ssh-agent.old /usr/bin/ssh-agent
fi
if [ -f /usr/sbin/sshd.old ];then
	\cp -f /usr/sbin/sshd.old /usr/sbin/sshd
fi
if [ -f /usr/libexec/openssh/sftp-server.old ];then
	\cp -f /usr/libexec/openssh/sftp-server.old  /usr/libexec/openssh/sftp-server
fi
if [ -f /etc/ssh/sshd_config.old ];then
	\cp -f /etc/ssh/sshd_config.old  /etc/ssh/sshd_config
fi
if [ -f /usr/lib/systemd/system/sshd.service.old ];then
	\cp -f /usr/lib/systemd/system/sshd.service.old  /usr/lib/systemd/system/sshd.service
fi

systemctl daemon-reload
systemctl restart sshd.service


%changelog
# TODO

