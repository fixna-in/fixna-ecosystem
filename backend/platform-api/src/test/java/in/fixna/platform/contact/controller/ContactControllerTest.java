package in.fixna.platform.contact.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import in.fixna.platform.contact.model.ContactMessage;
import in.fixna.platform.contact.service.ContactService;

/**
 * Corporate-site contact submission. Authentication is enforced by
 * SecurityConfig (POST /api/v1/contact is no longer permitAll — see
 * PublicEndpointComplianceTest); this unit test covers the controller's
 * delegation and response mapping with a mocked service.
 */
class ContactControllerTest {

    private final ContactService contactService = mock(ContactService.class);
    private final ContactController controller = new ContactController(contactService);

    private static ContactController.ContactRequest request() {
        ContactController.ContactRequest request = new ContactController.ContactRequest();
        request.setName("Test Person");
        request.setCompany("Acme");
        request.setEmail("test@example.com");
        request.setPhone("+91 98765 43210");
        request.setRequirement("We need a Kafka-based integration platform.");
        return request;
    }

    @Test
    void recordsEnquiryAndReturns202() {
        ContactMessage saved = ContactMessage.builder()
                .name("Test Person")
                .email("test@example.com")
                .requirement("We need a Kafka-based integration platform.")
                .build();
        when(contactService.saveEnquiry(anyString(), anyString(), anyString(), anyString(), anyString()))
                .thenReturn(saved);

        ResponseEntity<?> response = controller.submitEnquiry(request());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        assertThat(response.getBody()).isInstanceOf(ContactController.ContactResponse.class);
        ContactController.ContactResponse body = (ContactController.ContactResponse) response.getBody();
        assertThat(body.isOk()).isTrue();
        assertThat(body.getMessageEntity()).isSameAs(saved);
        verify(contactService).saveEnquiry(
                "Test Person", "Acme", "test@example.com", "+91 98765 43210",
                "We need a Kafka-based integration platform.");
    }

    @Test
    void returns500WithoutDetailsWhenServiceFails() {
        when(contactService.saveEnquiry(anyString(), anyString(), anyString(), anyString(), anyString()))
                .thenThrow(new RuntimeException("secret internal detail"));

        ResponseEntity<?> response = controller.submitEnquiry(request());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        ContactController.ContactResponse body = (ContactController.ContactResponse) response.getBody();
        assertThat(body.isOk()).isFalse();
        assertThat(body.getMessage()).isEqualTo("Could not record enquiry right now.");
        assertThat(body.getMessage()).doesNotContain("secret internal detail");
    }
}