/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package eventmangementsystem.rmi.dto;

/**
 *
 * @author zeina
 */

import java.io.Serializable;
import java.time.Instant;

public class OfflineCheckInRecordDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String recordId;
    private String qrPayload;
    private String ticketId;
    private String gateId;
    private String zoneId;
    private String staffId;

    private Instant scanTime;
    private int deviceSequence;

    private String offlineOutcome;
    private String rejectionReason;

    public OfflineCheckInRecordDTO() {
}

    public String getRecordId() {
        return recordId;
    }

    public void setRecordId(String recordId) {
        this.recordId = recordId;
    }

    public String getQrPayload() {
        return qrPayload;
    }

    public void setQrPayload(String qrPayload) {
        this.qrPayload = qrPayload;
    }

    public String getTicketId() {
        return ticketId;
    }

    public void setTicketId(String ticketId) {
        this.ticketId = ticketId;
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

    public int getDeviceSequence() {
        return deviceSequence;
    }

    public void setDeviceSequence(int deviceSequence) {
        this.deviceSequence = deviceSequence;
    }

    public String getOfflineOutcome() {
        return offlineOutcome;
    }

    public void setOfflineOutcome(String offlineOutcome) {
        this.offlineOutcome = offlineOutcome;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public void setRejectionReason(String rejectionReason) {
        this.rejectionReason = rejectionReason;
    }
}

