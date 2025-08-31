
#include <chrono>
#include <iostream>
#include <memory>
#include <random>
#include <string>
#include <thread>
#include <x86intrin.h>

#include <grpc/grpc.h>
#include <grpcpp/channel.h>
#include <grpcpp/client_context.h>
#include <grpcpp/create_channel.h>
#include <grpcpp/security/credentials.h>

#include "ctl.grpc.pb.h"

using grpc::Channel;
using grpc::ClientContext;
using grpc::ClientReader;
using grpc::ClientReaderWriter;
using grpc::ClientWriter;
using grpc::Status;

class CtlClient
{
public:
    CtlClient(std::shared_ptr<grpc::Channel> channel,int rate,int burst)
        : stub_(controller::CtlService::NewStub(channel)){
            this->rate=rate;
            this->burst=burst;
        };

    void Run()
    {
        
        stream_=stub_->Subscribe(&context_);

        total = 1000000;

        std::thread thread_for_request
        {
            [this] {
                std::cout << "Write begin" << std::endl;
                uint64_t seq = 0;
                uint64_t cycles = __rdtsc();
                std::this_thread::sleep_for(std::chrono::seconds(1));
                uint64_t freq = __rdtsc() - cycles;

                uint64_t interval = freq/rate;

                std::string msg="0123456789";
                for(int i=0;i<6;i++){
                    msg+="0123456789";
                }
                std::cout << "freq " << freq << std::endl;
                std::cout << "interval " << interval << std::endl;
                std::cout << "seq " << seq << std::endl;
                std::cout << "total " << total << std::endl;
                uint64_t start = __rdtsc();
                uint64_t last = start;
                
                bool closed=false;    
                while ((seq < total)&& !closed)
                {                                    
                    for (int i = 0; i < burst; i++){
                        controller::CtlReq request;
                        request.set_seq(seq++);
                        request.set_time(__rdtsc());
                        request.set_msg(msg);

                        if (!stream_->Write(request))
                        {
                            std::cout << "the stream has be closed" << std::endl;
                            closed=true;                            
                            break;
                        }
                        //std::cout << "request " << request.seq() << std::endl;
                    }

                    while (cycles<last+interval)
                    {
                        cycles=__rdtsc();
                    }

                    last=cycles;
                }
                stream_->WritesDone();
                std::cout << "Write " << total*freq/(last-start) << " tps"<< std::endl;
                std::cout << "Write end" << std::endl;
            }
        };

        uint64_t cycles = __rdtsc();
        std::this_thread::sleep_for(std::chrono::seconds(1));
        uint64_t freq = __rdtsc() - cycles;
        std::cout << "Read begin" << std::endl;
        uint64_t count = 0;
        uint64_t delay = 0;
        while (count < total)
        {
            controller::CtlResp response;
            if (!stream_->Read(&response))
            {
                std::cout << "the stream has be closed" << std::endl;
                break;
            }
            else
            {
                count++;
                delay += __rdtsc() - response.time();
                //std::cout << "response " << response.seq()  << std::endl;
            }
        }

        std::this_thread::sleep_for(std::chrono::seconds(3));
        std::cout << "total delay " << delay << std::endl;
        std::cout << "count " << count << std::endl;        
        std::cout << "avg delay " << delay / freq / (count / 1000000) << " us" << std::endl;

        
        grpc::Status status = stream_->Finish();

        std::cout << "stream_->Finish" << std::endl;

        if (thread_for_request.joinable()) { thread_for_request.join(); }

        std::cout << "end of Run" << std::endl;
    }

private:
    std::unique_ptr<controller::CtlService::Stub> stub_;
    grpc::ClientContext context_;
    std::shared_ptr<ClientReaderWriter<controller::CtlReq, controller::CtlResp>> stream_;
    uint64_t total ;
    int rate;
    int burst;
};

int main(int argc,char *argv[])
{
    std::string ip;
    int rate = 1;
    int burst = 1;
    if (argc < 3)
	{
		printf("usage: ./client ip rate burst\r\n\n");
		return 0;
	}
    ip=argv[1];
    rate = atoi(argv[2]);
    burst = atoi(argv[3]);


    grpc::ChannelArguments ch_args;
    ch_args.SetCompressionAlgorithm(GRPC_COMPRESS_NONE);
    ch_args.SetMaxSendMessageSize(std::numeric_limits<int>::max());
    ch_args.SetMaxReceiveMessageSize(std::numeric_limits<int>::max());

    //create a gRPC channel for our stub, specifying the server address and port we want to connect to
    CtlClient client(grpc::CreateCustomChannel(ip+":30003",
                                         grpc::InsecureChannelCredentials(),ch_args),rate,burst);

    client.Run();

    std::cout << "end of main" << std::endl;

    return 0;
}