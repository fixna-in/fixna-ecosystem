package in.fixna.platform.websiteaudit.audit;

public interface AuditPublisher {

    void publish(AuditEvent event);
}