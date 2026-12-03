package com.university_cms.service.user;

import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.stereotype.Service;

@Service
public class UserSessionService {

    private final SessionRegistry sessionRegistry;

    public UserSessionService(SessionRegistry sessionRegistry) {
        this.sessionRegistry = sessionRegistry;
    }

    public void expireAll(Long userId) {

        for (Object principal : sessionRegistry.getAllPrincipals()) {
            if (principal instanceof CurrentUser currentUser && userId.equals(currentUser.getId())) {
                for (SessionInformation session : sessionRegistry.getAllSessions(principal, false)) {
                    session.expireNow();
                }
            }
        }

    }

    public void expireOthers(CurrentUser currentUser, String currentSessionId) {

        for (SessionInformation session : sessionRegistry.getAllSessions(currentUser, false)) {
            if (!session.getSessionId().equals(currentSessionId)) {
                session.expireNow();
            }
        }

    }

}
