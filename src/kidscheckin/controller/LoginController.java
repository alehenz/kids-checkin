package kidscheckin.controller;

import kidscheckin.model.Person;
import kidscheckin.service.AuthService;
import kidscheckin.service.Session;

public class LoginController {

    private final AuthService authService;
    private final Session session;

    public LoginController(AuthService authService, Session session) {
        this.authService = authService;
        this.session = session;
    }

    public Person login(String username, char[] password) {
        Person person = authService.login(username, new String(password));
        session.setCurrentUser(person);
        return person;
    }
}
