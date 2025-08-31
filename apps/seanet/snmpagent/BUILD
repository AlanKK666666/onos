COMPILE_DEPS = CORE_DEPS + JACKSON + METRICS + KRYO + CLI + REST+[
     "@concurrent_trees//jar",     
    '//core/common:onos-core-common',
    '//core/store/serializers:onos-core-serializers',   
    "//protocols/pof/pofio:onos-protocols-pof-pofio",    
    '//protocols/pof/api:onos-protocols-pof-api',     
]


osgi_jar (
    karaf_command_packages = [
        "nnnmc.seanet.controller.snmp.agent.cli"
    ],
    deps = COMPILE_DEPS,
)


onos_app (
    title = 'SEANET SNMP Agent',
    category = 'Traffic Steering',
    url = 'http://onosproject.org',
    description = 'SEANET SNMP Agent.',
    version = "2024.2.21.1746",
)
