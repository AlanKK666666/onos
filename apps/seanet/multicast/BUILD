APPS = [
    "org.onosproject.pof",
]

COMPILE_DEPS = CORE_DEPS + JACKSON + CLI+ REST+ [
    "@joda_time//jar",
	"@jackson_core_asl//jar",
    "@jackson_mapper_asl//jar",
    "@jackson_dataformat_yaml//jar",
    "@org_apache_karaf_shell_console//jar", 
    "@concurrent_trees//jar",
    "@servlet_api//jar",
    "//protocols/pof/pofio:onos-protocols-pof-pofio",    
    "//core/store/serializers:onos-core-serializers", 
    "//core/common:onos-core-common",  
    '//protocols/pof/api:onos-protocols-pof-api',
    '//apps/seanet/common-util:onos-app-common-util',
]

TEST_DEPS = TEST + NETTY + [
                    "@commons_math3//jar",
                    "@io_netty_netty_handler//jar",
                    "@io_netty_netty_codec//jar",
                    "@io_netty_netty_resolver//jar",
                    "@io_netty_netty_resolver_dns//jar",
                    "@io_netty_netty_handler_proxy//jar",
                    "@io_netty_netty_transport//jar",
                    "@io_netty_netty_transport_native_unix_common//jar",
                    "@io_netty_netty_transport_native_epoll//jar",
                    "@io_netty_netty_codec_dns//jar",
                    "@io_netty_netty_codec_http2//jar",
                    "@io_netty_netty_codec_http//jar",
                    "@io_netty_netty_codec_socks//jar",
                    "@io_netty_netty_transport_classes_kqueue//jar",
                    "@io_netty_netty_tcnative_boringssl//jar",
                    "@io_netty_netty_incubator_channel_uring//jar",
                    "@jackson_dataformat_yaml//jar",
                    "//core/api:onos-api-tests",
                    "@slf4j_api//jar",
                    "@slf4j_jdk14//jar",
                    ]

osgi_jar_with_tests (
    karaf_command_packages = [
        "nnnmc.seanet.multicast.cli",
    ],
    test_deps = TEST_DEPS,
    deps = COMPILE_DEPS,
    import_packages = '*,org.onosproject.cli.net',
)


BUNDLES = [
	'//apps/seanet/multicast:onos-apps-seanet-multicast',
    '//apps/seanet/common-util:onos-app-common-util',
]

onos_app (
    title = 'SEANET Multicast App',
    category = 'Traffic Steering',
    url = 'http://onosproject.org',
    description = 'SEANET Multicast App.',
    included_bundles = BUNDLES,
    required_apps = APPS,
    version = '2024.8.20.1530',
)