package nnnmc.seanet.controller.hca.event;

public interface Event {
	public void addListener(Listener listener);
	public void deleteListener(Listener listener);
	public void notifyListener();
}
