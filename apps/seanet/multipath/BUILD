APPS = [
    "org.onosproject.pof",
]

COMPILE_DEPS = CORE_DEPS + CLI + JACKSON + [
    "@minimal_json//jar",
    "@sshd_core//jar",
    "//protocols/p4runtime/model:onos-protocols-p4runtime-model",
    "//protocols/p4runtime/api:onos-protocols-p4runtime-api",
    "//drivers/default:onos-drivers-default",
    "//pipelines/basic:onos-pipelines-basic",
    "//core/store/serializers:onos-core-serializers",
    "//apps/seanet/common-util:onos-app-common-util",
    "//protocols/pof/api:onos-protocols-pof-api",
    "//protocols/pof/pofio:onos-protocols-pof-pofio",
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

osgi_jar_with_tests(
    import_packages = "*,org.onosproject.cli.net",
    karaf_command_packages = [
        "nnnmc.seanet.controller.multipath.cli",
    ],
    test_deps = TEST_DEPS,
    visibility = ["//visibility:public"],
    deps = COMPILE_DEPS,
)
#osgi_jar(
#    karaf_command_packages = [
#        "nnnmc.seanet.controller.multipath.cli"
#    ],
#    deps = COMPILE_DEPS,
#)

BUNDLES = [
    "//apps/seanet/common-util:onos-app-common-util",
    "//apps/seanet/multipath:onos-apps-seanet-multipath",
]

onos_app(
    app_name = "org.onosproject.seanet.multipath",
    category = "SEANET MULTIPATH",
    description = "seanet multipath",
    included_bundles = BUNDLES,
    required_apps = APPS,
    title = "SEANET MultiPath App",
    url = "http://onosproject.org",
    version = "2024.8.8.1816",
)
