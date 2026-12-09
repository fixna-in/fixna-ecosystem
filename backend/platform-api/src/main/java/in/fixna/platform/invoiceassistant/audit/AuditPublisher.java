package in.fixna.platform.invoiceassistant.audit;

public interface AuditPublisher {
    void publish(AuditEvent event);
}
