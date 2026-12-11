package in.fixna.platform.contact.service;

import in.fixna.platform.contact.model.ContactMessage;
import in.fixna.platform.contact.repository.ContactRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ContactService {

    private final ContactRepository contactRepository;

    @Transactional
    public ContactMessage saveEnquiry(String name, String company, String email, String phone, String requirement) {
        ContactMessage message = ContactMessage.builder()
                .name(name)
                .company(company)
                .email(email)
                .phone(phone)
                .requirement(requirement)
                .build();
        return contactRepository.save(message);
    }
}
