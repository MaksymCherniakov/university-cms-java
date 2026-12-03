package com.university_cms.service.user;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;

import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserSessionServiceTest {

    private final CurrentUser sessionOwner = new CurrentUser(1L, "owner@test.example", "hash",
            AuthorityUtils.createAuthorityList("ROLE_STAFF"), true);

    private final CurrentUser otherSessionOwner = new CurrentUser(2L, "other@test.example", "hash",
            AuthorityUtils.createAuthorityList("ROLE_ADMIN"), true);

    private final SessionInformation currentSession = new SessionInformation(sessionOwner, "current-session", new Date());
    private final SessionInformation otherSession   = new SessionInformation(sessionOwner, "other-session", new Date());
    private final SessionInformation otherUserSession =
            new SessionInformation(otherSessionOwner, "other-user-session", new Date());

    @Mock
    private SessionRegistry sessionRegistry;

    @InjectMocks
    private UserSessionService userSessionService;

    @Test
    void expireAll_shouldExpireEverySessionOfUserAndNoOthers_whenUserHasSessions() {

        when(sessionRegistry.getAllPrincipals()).thenReturn(List.of(sessionOwner, otherSessionOwner));
        when(sessionRegistry.getAllSessions(sessionOwner, false)).thenReturn(List.of(currentSession, otherSession));

        userSessionService.expireAll(sessionOwner.getId());

        assertThat(currentSession.isExpired()).isTrue();
        assertThat(otherSession.isExpired()).isTrue();
        assertThat(otherUserSession.isExpired()).isFalse();
        verify(sessionRegistry, never()).getAllSessions(otherSessionOwner, false);

    }

    @Test
    void expireAll_shouldExpireNothing_whenUserHasNoSessions() {

        when(sessionRegistry.getAllPrincipals()).thenReturn(List.of(otherSessionOwner));

        userSessionService.expireAll(sessionOwner.getId());

        assertThat(otherUserSession.isExpired()).isFalse();
        verify(sessionRegistry, never()).getAllSessions(otherSessionOwner, false);

    }

    @Test
    void expireOthers_shouldExpireOtherSessionsAndKeepCurrentOne_whenUserHasTwoSessions() {

        when(sessionRegistry.getAllSessions(sessionOwner, false)).thenReturn(List.of(currentSession, otherSession));

        userSessionService.expireOthers(sessionOwner, currentSession.getSessionId());

        assertThat(otherSession.isExpired()).isTrue();
        assertThat(currentSession.isExpired()).isFalse();

    }

}
