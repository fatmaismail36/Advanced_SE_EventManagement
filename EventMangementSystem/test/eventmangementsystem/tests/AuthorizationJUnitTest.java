package eventmangementsystem.tests;

import eventmangementsystem.audit.AuditLogService;
import eventmangementsystem.auth.*;
import org.junit.Before;
import org.junit.After;
import org.junit.Test;
import static org.junit.Assert.*;
import static eventmangementsystem.tests.TestData.*;

public class AuthorizationJUnitTest {
    private UserAccountManager accounts;
    private RolePermissionManager roles;
    private AuthorizationService auth;
    private String userId;
    private static final String EMAIL="junit@example.com", PASSWORD="JUnitOnly-123456";
    @Before public void setUp() {
        AuditLogService audit=new AuditLogService("JUnit",90);
        accounts=new UserAccountManager(audit,(email,token)->false);
        roles=new RolePermissionManager(accounts);
        auth=new AuthorizationService(accounts,roles,audit);
        userId=accounts.createUserAccount(pairs("fullName","JUnit Attendee","email",EMAIL,"password",PASSWORD));
        assertNotNull(userId);
        assertTrue(roles.assignRole(userId,"ATTENDEE"));
    }
    @After public void tearDown() { if (userId!=null) auth.terminateUserSessions(userId); }
    @Test public void validLoginAndLogout() {
        String token=auth.authenticate(EMAIL,PASSWORD);
        assertNotNull(token);
        assertTrue(auth.validateSession(token));
        assertEquals(userId,auth.getSessionUser(token));
        assertTrue(auth.terminateSession(token));
        assertFalse(auth.validateSession(token));
    }
    @Test public void wrongPasswordRejected() { assertNull(auth.authenticate(EMAIL,"WrongPassword123")); }
    @Test public void attendeeCannotEscalatePrivileges() {
        assertTrue(auth.authorize(userId,"MAKE_PAYMENT"));
        assertFalse(auth.authorize(userId,"MANAGE_ROLES"));
        assertFalse(roles.assignRole(userId,"SUPER_ADMIN"));
    }
    @Test public void suspensionInvalidatesExistingSession() {
        String token=auth.authenticate(EMAIL,PASSWORD);
        assertNotNull(token);
        assertTrue(accounts.suspendAccount(userId,"JUnit test"));
        assertFalse(auth.validateSession(token));
        assertNull(auth.authenticate(EMAIL,PASSWORD));
    }
}
