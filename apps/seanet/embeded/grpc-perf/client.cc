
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
    CtlClient(std::shared_ptr<grpc::Channel> channel)
        : stub_(controller::CtlService::NewStub(channel)){};

    void Run()
    {
        grpc::ClientContext context;
        std::shared_ptr<ClientReaderWriter<controller::CtlReq, controller::CtlResp>> stream(stub_->Subscribe(&context));

        controller::CtlReq request;
        uint64_t seq = 0;
	    uint64_t cycles = __rdtsc();
        std::this_thread::sleep_for (std::chrono::seconds(1));
	    uint64_t freq = __rdtsc() - cycles;

        uint64_t count= 1000000;
        uint64_t delay = 0;
        while (seq < count)
        {
            request.set_seq(seq++);            
            request.set_time(__rdtsc());

            if (!stream->Write(request))
            {
                std::cout << "the stream has be closed" << std::endl;
                break;
            }

            controller::CtlResp response;
            if(!stream->Read(&response))
            {
                std::cout << "the stream has be closed" << std::endl;
                break;
            }else{
                delay+=__rdtsc()-response.time();
                //std::cout << "response " << response.seq() << " " << std::endl;
            }
        }

        std::cout << "avg delay " << delay/freq/(count/1000000) << " us" << std::endl;


        grpc::Status status = stream->Finish();
    }

private:
    std::unique_ptr<controller::CtlService::Stub> stub_;
};

int main()
{
    //create a gRPC channel for our stub, specifying the server address and port we want to connect to
    CtlClient client(grpc::CreateChannel("localhost:30003",
                                         grpc::InsecureChannelCredentials()));

    client.Run();

    return 0;
}