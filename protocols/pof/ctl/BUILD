COMPILE_DEPS = CORE_DEPS + KRYO + [
    "@io_netty_netty//jar",
    "@jeromq//jar",
	"@jnacl//jar",
	"//protocols/pof/api:onos-protocols-pof-api",
	"//protocols/pof/pofio:onos-protocols-pof-pofio",
    "//core/store/serializers:onos-core-serializers",
]

osgi_jar_with_tests(
    deps = COMPILE_DEPS,
)
