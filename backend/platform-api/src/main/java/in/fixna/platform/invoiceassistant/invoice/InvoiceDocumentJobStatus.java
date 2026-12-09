package in.fixna.platform.invoiceassistant.invoice;

/**
 * Lifecycle of an asynchronous invoice document extraction job.
 */
public enum InvoiceDocumentJobStatus {
    QUEUED,
    RUNNING,
    COMPLETED,
    FAILED,
    CANCELLED
}
