package eventmangementsystem.tests;

import eventmangementsystem.audit.AuditLogService;
import eventmangementsystem.analytics.*;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;
import static eventmangementsystem.tests.TestData.*;

public class SystemHealthJUnitTest {
    private AuditLogService audit;
    private SystemHealthMonitor monitor;
    @Before public void setUp(){audit=new AuditLogService("JUnit",90);monitor=new SystemHealthMonitor(audit,2000);}
    @Test public void failedServiceGeneratesOneAlertAndError(){
        monitor.registerService("TEST_SERVICE",()->false);
        assertEquals("UNAVAILABLE",monitor.checkServiceHealth("TEST_SERVICE"));
        assertEquals("UNAVAILABLE",monitor.checkServiceHealth("TEST_SERVICE"));
        assertEquals(1,monitor.getActiveAlerts().size());
        assertEquals(1,monitor.getErrorLog().size());
    }
    @Test public void resolvedAlertDoesNotReappearWhenMonitorIsReconstructed(){
        assertTrue(monitor.raiseHealthAlert("TEST_SERVICE","Controlled warning"));
        String id=value(monitor.getActiveAlerts().get(0),"alertId");
        SystemHealthMonitor rebuilt=new SystemHealthMonitor(audit,2000);
        rebuilt.restoreActiveAlerts();
        assertEquals(1,rebuilt.getActiveAlerts().size());
        assertTrue(rebuilt.resolveAlert(id));
        SystemHealthMonitor afterResolution=new SystemHealthMonitor(audit,2000);
        afterResolution.restoreActiveAlerts();
        assertTrue(afterResolution.getActiveAlerts().isEmpty());
    }
    @Test(expected=IllegalArgumentException.class) public void invalidThresholdRejected(){monitor.configureAlertThreshold(0);}
}
