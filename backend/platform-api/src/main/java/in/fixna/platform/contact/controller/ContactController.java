package in.fixna.platform.contact.controller;
import io.swagger.v3.oas.annotations.tags.Tag;

import in.fixna.platform.contact.model.ContactMessage;
import in.fixna.platform.contact.service.ContactService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/contact")
@RequiredArgsConstructor
@Tag(name = "platform")
public class ContactController {

    private final ContactService contactService;

    @PostMapping
    public ResponseEntity<?> submitEnquiry(@Valid @RequestBody ContactRequest request) {
        try {
            ContactMessage message = contactService.saveEnquiry(
                    request.getName(),
                    request.getCompany(),
                    request.getEmail(),
                    request.getPhone(),
                    request.getRequirement()
            );
            return ResponseEntity.status(HttpStatus.ACCEPTED).body(new ContactResponse(true, message, "Enquiry recorded successfully."));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ContactResponse(false, null, "Could not record enquiry right now."));
        }
    }

    @Data
    public static class ContactRequest {
        @NotBlank(message = "Name is required.")
        @Size(max = 120)
        private String name;

        @Size(max = 200)
        private String company;

        @NotBlank(message = "Email is required.")
        @Email(message = "Enter a valid email address.")
        @Size(max = 320)
        private String email;

        @Size(max = 40)
        private String phone;

        @NotBlank(message = "Tell us what you are building.")
        @Size(max = 5000)
        private String requirement;
    }

    @Data
    @AllArgsConstructor
    public static class ContactResponse {
        private boolean ok;
        private ContactMessage messageEntity;
        private String message;
    }
}
