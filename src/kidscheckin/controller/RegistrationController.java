package kidscheckin.controller;

import kidscheckin.service.RegistrationService;

public class RegistrationController {

    private final RegistrationService registrationService;

    public RegistrationController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    public void onRegisterParent(String familyName, String address, String first, String last, String email,
                                 String phone, String username, char[] password, char[] confirm) {
        registrationService.registerParent(familyName, address, first, last, email, phone, username,
                new String(password), new String(confirm));
    }

    public void onClaimAccount(String lastName, String phone, String username, char[] password, char[] confirm) {
        registrationService.claimAccount(lastName, phone, username, new String(password), new String(confirm));
    }
}
