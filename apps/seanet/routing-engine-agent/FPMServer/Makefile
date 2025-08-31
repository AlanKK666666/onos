# Location of quagga code. This is required because we depend on the
# header file that defines the FPM interface: fpm/fpm.h.

ifeq ($(FRR_INCLUDE_DIR),)
    FRR_INCLUDE_DIR :=/home/jiaxh/frr
    export FRR_INCLUDE_DIR
endif

ifeq ($(FRR_LIB_DIR),)
    FRR_LIB_DIR :=/usr/local/lib
    export FRR_LIB_DIR
endif


FPMServer : FPMServer.c cJSON.c cJSON.h
	gcc  -o $@ -g -I$(FRR_INCLUDE_DIR) $^ -lcurl

clean :
	@-rm -f FPMServer
