package nnnmc.seanet.multicast3;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.onosproject.floodlightpof.protocol.action.OFAction;

public class MulticastIns {
	OFAction maction;
	int    mactionlen;//1-short,one action;2-long,two actions

    private final Logger log = LoggerFactory.getLogger(getClass());


	public MulticastIns(OFAction action,int      actionlen){
		maction = action;
		mactionlen = actionlen;
	}

	public OFAction getAction(){ 
		return maction;
	}

	public int getActionLen(){ 
		return mactionlen;
	}
}
