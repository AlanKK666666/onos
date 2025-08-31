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
	"//apps/seanet/api:onos-apps-seanet-api",
	"//apps/seanet/deviceInfo:onos-apps-seanet-deviceInfo"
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

    deps = COMPILE_DEPS,
    import_packages = '*,org.onosproject.cli.net',
    web_context = '/onos/app',
    api_title = 'ONOS DEVICE INFO',
    api_version = '1.0',
    api_description = 'REST API for DEVICE INFO',
    api_package = 'nnnmc.seanet.deviceInfo',
)


onos_app(
    app_name = "org.onosproject.deviceInfo",
    category = "Traffic Engineering",
    description = "Device Info",
    included_bundles = BUNDLES,
    excluded_bundles = EXCLUDED_BUNDLES,
    title = "deviceInfo",
    url = "http://onosproject.org",

)
