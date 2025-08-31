Name:        routingengine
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
/home/libvirt/images/basic.img.tar.gz

%post

tar xzf /home/libvirt/images/basic.img.tar.gz -C /home/libvirt/images/

echo "routingengine installed"


%preun



%postun



%changelog
# TODO

