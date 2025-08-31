COMPILE_DEPS = CORE_DEPS + JACKSON + CLI + REST + [
    "@commons_beanutils//jar",
    "@jackson_core_asl//jar",
     "@jackson_mapper_asl//jar",
    "//protocols/pof/pofio:onos-protocols-pof-pofio",
	'//protocols/pof/api:onos-protocols-pof-api', 
	'//apps/seanet/api:onos-apps-seanet-api',
    "//pipelines/basic:onos-pipelines-basic",
]

osgi_jar (
    karaf_command_packages = [
        "nnnmc.seanet.controller.multipartRequest.cli"
    ],
    deps = COMPILE_DEPS,
    import_packages = '*,org.onosproject.cli.net',
    web_context = '/onos/seanet/multipartRequest',
    api_title = 'ONOS multipartRequest App API',
    api_version = '1.0',
    api_description = 'REST API for multipartRequest App',
    api_package = 'nnnmc.seanet.controller.multipartRequest.web',
)

BUNDLES = [
    '//apps/seanet/api:onos-apps-seanet-api',
	'//apps/seanet/multipartRequest:onos-apps-seanet-multipartRequest',
]

onos_app (
    title = 'SEANET MultipartRequest App',
    category = 'Traffic Steering',
    url = 'http://onosproject.org',
    description = 'SEANET MultipartRequest App.',
    included_bundles = BUNDLES,
)