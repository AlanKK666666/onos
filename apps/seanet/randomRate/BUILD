COMPILE_DEPS = CORE_DEPS  + JACKSON + CLI + [
    "@jackson_core_asl//jar",
    "@jackson_mapper_asl//jar",
    "@org_apache_karaf_shell_console//jar",
    "@concurrent_trees//jar",
    "//protocols/pof/pofio:onos-protocols-pof-pofio",
    "//core/store/serializers:onos-core-serializers",
    "//core/common:onos-core-common",
    '//protocols/pof/api:onos-protocols-pof-api',

    '//apps/seanet/api:onos-apps-seanet-api',

]

osgi_jar(
    karaf_command_packages = [
        "nnnmc.seanet.controller.randomrate.cli"
    ],
    deps = COMPILE_DEPS,
)

BUNDLES = [
    "//apps/seanet/randomRate:onos-apps-seanet-randomRate",
]

onos_app(
    app_name = "org.onosproject.seanet.randomrate",
    category = "SEANET RANDOMRATE",
    description = "seanet randomrate",
    included_bundles = BUNDLES,
    required_apps = [
       
    ],
    title = "SEANET RandomRate App",
    url = "http://onosproject.org",
    version = '1.0.1',
)
