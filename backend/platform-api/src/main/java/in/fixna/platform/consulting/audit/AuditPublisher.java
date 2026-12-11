package in.fixna.platform.consulting.audit;

public interface AuditPublisher {

    void publish(AuditEvent event);
}
