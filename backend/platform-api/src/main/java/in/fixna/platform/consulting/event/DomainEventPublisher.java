package in.fixna.platform.consulting.event;

public interface DomainEventPublisher {

    void publish(DomainEvent event);
}
