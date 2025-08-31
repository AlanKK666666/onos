COMPILE_DEPS = CORE_DEPS + JACKSON + CLI + REST+[
    "@joda_time//jar",
	"@jackson_core_asl//jar",
    "@jackson_mapper_asl//jar", 
    "@org_apache_karaf_shell_console//jar", 
    "@concurrent_trees//jar",
    "@servlet_api//jar",	
    "//protocols/pof/pofio:onos-protocols-pof-pofio",    
    '//protocols/pof/api:onos-protocols-pof-api', 
    '//apps/routing-api:onos-apps-routing-api',	
    
	"@libvirt//jar",
	"@jna_osgi//jar",
	"@httpclient_osgi//jar",
	"@httpcore_osgi//jar",
	"@io_netty_netty//jar",
	"//protocols/ovsdb/api:onos-protocols-ovsdb-api",
    "//protocols/ovsdb/rfc:onos-protocols-ovsdb-rfc",
    "//apps/seanet/api:onos-apps-seanet-api", 
]


BUNDLES = [
	"@libvirt//jar",
	"@jna_osgi//jar",
	"@org_apache_servicemix_bundles_dom4j//jar",
	"@httpclient_osgi//jar",
	"@httpcore_osgi//jar",
	"@io_netty_netty//jar",
	"//apps/seanet/kvm-conf:onos-apps-seanet-kvm-conf",
	"//apps/seanet/api:onos-apps-seanet-api",
]

EXCLUDED_BUNDLES = [
	"@libvirt//jar",
	"@jna_osgi//jar",
	"@httpclient_osgi//jar",
	"@httpcore_osgi//jar",
	"@org_apache_servicemix_bundles_dom4j//jar",
	"@io_netty_netty//jar",
]

osgi_jar(
    karaf_command_packages = [
        "nnnmc.seanet.kvmConf.cli",
    ],
    deps = COMPILE_DEPS,
     import_packages = '*,org.onosproject.cli.net',
    web_context = '/onos/app',
    api_title = 'ONOS Fib App API',
    api_version = '1.0',
    api_description = 'REST API for Fib App',
    api_package = 'nnnmc.seanet.kvmConf',
)


onos_app(
    app_name = "org.onosproject.kvm-conf",
    category = "Traffic Engineering",
    description = "Virtual machine management Application",
    included_bundles = BUNDLES,
    excluded_bundles = EXCLUDED_BUNDLES,
    title = "kvm-conf",
    url = "http://onosproject.org",
	required_apps = [
        "org.onosproject.ovsdb-base",
        "org.onosproject.drivers.ovsdb",
    ],
	resources = glob(["src/main/resources/**"]),
    resources_root = "src/main/resources",
)
