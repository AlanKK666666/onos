package nnnmc.seanet.multicast.loadblance;

public abstract class AbstractLoadBalancerRule<T> implements Rule<T> {
    private LoadBalancer<T> lb;

    @Override
    public void setLoadBalancer(LoadBalancer<T> lb){
        this.lb = lb;
    }

    @Override
    public LoadBalancer<T> getLoadBalancer(){
        return lb;
    }
}
