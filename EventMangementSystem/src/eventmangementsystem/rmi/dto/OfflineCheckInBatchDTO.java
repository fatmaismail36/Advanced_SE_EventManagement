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
import java.util.ArrayList;

public class OfflineCheckInBatchDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String batchId;
    private String sessionId;
    private String eventId;
    private String deviceId;
    private String staffId;

    private Instant cacheGeneratedAt;
    private Instant sentAt;

    private ArrayList<OfflineCheckInRecordDTO> records;

    public OfflineCheckInBatchDTO() {
        records = new ArrayList<>();
    }

    public String getBatchId() {
        return batchId;
    }

    public void setBatchId(String batchId) {
        this.batchId = batchId;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getEventId() {
        return eventId;
    }

    public void setEventId(String eventId) {
        this.eventId = eventId;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public void setDeviceId(String deviceId) {
        this.deviceId = deviceId;
    }

    public String getStaffId() {
        return staffId;
    }

    public void setStaffId(String staffId) {
        this.staffId = staffId;
    }

    public Instant getCacheGeneratedAt() {
        return cacheGeneratedAt;
    }

    public void setCacheGeneratedAt(Instant cacheGeneratedAt) {
        this.cacheGeneratedAt = cacheGeneratedAt;
    }

    public Instant getSentAt() {
        return sentAt;
    }

    public void setSentAt(Instant sentAt) {
        this.sentAt = sentAt;
    }

    public ArrayList<OfflineCheckInRecordDTO> getRecords() {
        return records;
    }

    public void setRecords(
            ArrayList<OfflineCheckInRecordDTO> records) {
        this.records = records;
    }
}
