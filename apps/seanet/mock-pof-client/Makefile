
INCLUDE_DIRS = -I./
LIB_DIRS = 
CPPLIBS = -lpthread
CMODE = -O2 -g


all : client server relay
.PHONY : clean

client : client.o
	$(CROSS_COMPILE)gcc $^ $(CMODE) $(INCLUDE_DIRS) -o client $(INCLUDE_DIRS) $(LIB_DIRS) $(CPPLIBS)

relay : relay.o
	$(CROSS_COMPILE)gcc $^ $(CMODE) $(INCLUDE_DIRS) -o relay $(INCLUDE_DIRS) $(LIB_DIRS) $(CPPLIBS)

server : server.o
	$(CROSS_COMPILE)gcc $^ $(CMODE) $(INCLUDE_DIRS) -o server $(INCLUDE_DIRS) $(LIB_DIRS) $(CPPLIBS)

%.o : %.c
	$(CROSS_COMPILE)gcc $(CMODE) $(INCLUDE_DIRS) -c -o $@ $<

clean:
	rm -f $(TARGET) *.o



