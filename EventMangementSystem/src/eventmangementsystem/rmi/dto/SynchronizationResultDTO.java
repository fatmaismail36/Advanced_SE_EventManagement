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
import java.util.ArrayList;
import java.time.Instant;

public class SynchronizationResultDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String batchId;

    private int successfulCount;
    private int rejectedCount;
    private int conflictCount;
    
    private Instant receivedAt;
    private Instant completedAt;

    private ArrayList<ScanResultDTO> recordResults;

    public SynchronizationResultDTO() {
        recordResults = new ArrayList<>();
    }

    public String getBatchId() {
        return batchId;
    }

    public void setBatchId(String batchId) {
        this.batchId = batchId;
    }

    public int getSuccessfulCount() {
        return successfulCount;
    }

    public void setSuccessfulCount(int successfulCount) {
        this.successfulCount = successfulCount;
    }

    public int getRejectedCount() {
        return rejectedCount;
    }

    public void setRejectedCount(int rejectedCount) {
        this.rejectedCount = rejectedCount;
    }

    public int getConflictCount() {
        return conflictCount;
    }

    public void setConflictCount(int conflictCount) {
        this.conflictCount = conflictCount;
    }

    public ArrayList<ScanResultDTO> getRecordResults() {
        return recordResults;
    }

    public void setRecordResults(
            ArrayList<ScanResultDTO> recordResults) {
        this.recordResults = recordResults;
    }
    public Instant getReceivedAt() {
    return receivedAt;
}

public void setReceivedAt(Instant receivedAt) {
    this.receivedAt = receivedAt;
}

public Instant getCompletedAt() {
    return completedAt;
}

public void setCompletedAt(Instant completedAt) {
    this.completedAt = completedAt;
}
}
