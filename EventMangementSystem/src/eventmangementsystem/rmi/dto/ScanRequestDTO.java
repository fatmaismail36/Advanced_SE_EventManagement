/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package eventmangementsystem.rmi.dto;

/**
 *
 * @author DELL
 */

import java.io.Serializable;
import java.time.Instant;

   public class ScanRequestDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String requestId;
    private String sessionId;
    private String qrPayload;
    private String eventId;
    private String gateId;
    private String zoneId;
    private String staffId;
    private Instant scanTime;
    
   public ScanRequestDTO() {
}
    public String getRequestId() {
        return requestId;
    }

    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getQrPayload() {
        return qrPayload;
    }

    public void setQrPayload(String qrPayload) {
        this.qrPayload = qrPayload;
    }

    public String getEventId() {
        return eventId;
    }

    public void setEventId(String eventId) {
        this.eventId = eventId;
    }

    public String getGateId() {
        return gateId;
    }

    public void setGateId(String gateId) {
        this.gateId = gateId;
    }

    public String getZoneId() {
        return zoneId;
    }

    public void setZoneId(String zoneId) {
        this.zoneId = zoneId;
    }

    public String getStaffId() {
        return staffId;
    }

    public void setStaffId(String staffId) {
        this.staffId = staffId;
    }

    public Instant getScanTime() {
        return scanTime;
    }

    public void setScanTime(Instant scanTime) {
        this.scanTime = scanTime;
    }
}
