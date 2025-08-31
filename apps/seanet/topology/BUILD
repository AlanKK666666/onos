COMPILE_DEPS = CORE_DEPS + [
	"@io_netty_netty//jar",
	"//apps/seanet/api:onos-apps-seanet-api",
    "//protocols/ospf/api:onos-protocols-ospf-api",
    "//protocols/ospf/protocol:onos-protocols-ospf-protocol",
    "//protocols/isis/api:onos-protocols-isis-api",
    "//protocols/isis/isisio:onos-protocols-isis-isisio",
]

BUNDLES = [
	"@io_netty_netty//jar",
	"//apps/seanet/api:onos-apps-seanet-api",
	"//apps/seanet/topology:onos-apps-seanet-topology",
    "//protocols/ospf/api:onos-protocols-ospf-api",
    "//protocols/ospf/protocol:onos-protocols-ospf-protocol",
    "//protocols/isis/api:onos-protocols-isis-api",
    "//protocols/isis/isisio:onos-protocols-isis-isisio",
]

EXCLUDED_BUNDLES = [
	"@io_netty_netty//jar",
]

osgi_jar(
    deps = COMPILE_DEPS,
)

onos_app(
    app_name = "org.onosproject.topology",
    category = "Traffic Engineering",
    description = "SEANET Topology App",
    title = "SEANET Topology App",
    url = "http://onosproject.org",
    included_bundles = BUNDLES,
    excluded_bundles = EXCLUDED_BUNDLES,
	resources = glob(["src/main/resources/**"]),
    resources_root = "src/main/resources",
)
