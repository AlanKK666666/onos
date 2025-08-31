COMPILE_DEPS = CORE_DEPS + CLI+ JACKSON +REST+ [
    "@minimal_json//jar",
    "//protocols/p4runtime/model:onos-protocols-p4runtime-model",
    "//protocols/p4runtime/api:onos-protocols-p4runtime-api",
    "//drivers/default:onos-drivers-default",
    "//pipelines/basic:onos-pipelines-basic",
    "@jackson_core_asl//jar",
    "@jackson_mapper_asl//jar",
    "@org_apache_karaf_shell_console//jar",
    "@concurrent_trees//jar",
    "//protocols/pof/pofio:onos-protocols-pof-pofio",
    "//core/store/serializers:onos-core-serializers",
    "//core/common:onos-core-common",
    '//protocols/pof/api:onos-protocols-pof-api',
    '//apps/seanet/api:onos-apps-seanet-api',

    "@libvirt//jar",
    "@jna_osgi//jar",
    "@httpclient_osgi//jar",
    "@httpcore_osgi//jar",
    "@io_netty_netty//jar",

]

osgi_jar_with_tests (
    karaf_command_packages = [
        "nnnmc.seanet.resolving.cli",
    ],
    deps = COMPILE_DEPS,
    import_packages = '*,org.onosproject.cli.net',
)

BUNDLES = [
    '//apps/seanet/api:onos-apps-seanet-api',
    "//apps/seanet/resolving:onos-apps-seanet-resolving",
]

onos_app(
    title = "SEANET RESOLVING App",
    category = "SEANET RESOLVING",
    url = "http://onosproject.org",
    description = "seanet resolving",
    included_bundles = BUNDLES,
)
