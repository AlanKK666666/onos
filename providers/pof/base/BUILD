BUNDLES = [
	"@io_netty_netty//jar",
    "@jackson_core_asl//jar",
    "@jackson_mapper_asl//jar",
    "@com_google_guava_guava_testlib//jar",
    "@jeromq//jar",    
	"@jnacl//jar",
    '//protocols/pof/api:onos-protocols-pof-api',
    '//protocols/pof/ctl:onos-protocols-pof-ctl',
	'//protocols/pof/pofio:onos-protocols-pof-pofio',
    '//providers/pof/device:onos-providers-pof-device',
    '//providers/pof/packet:onos-providers-pof-packet',
    '//providers/pof/flow:onos-providers-pof-flow',
    '//providers/pof/group:onos-providers-pof-group',
    '//providers/pof/multipart:onos-providers-pof-multipart',
    '//providers/pof/metadata:onos-providers-pof-metadata',
]

onos_app (
    app_name = "org.onosproject.pof-base",
    title = "POF Base Provider",
    category = "Provider",
    url = "http://onosproject.org",
    description = "Provides the base suite of device, flow and packet providers that rely on the " +
                  "POF protocol to interact with network devices.",
    included_bundles = BUNDLES,
)