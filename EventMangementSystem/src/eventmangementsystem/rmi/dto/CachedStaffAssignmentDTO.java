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

public class CachedStaffAssignmentDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String shiftId;
    private String gateId;

    private Instant shiftStart;
    private Instant shiftEnd;

    public CachedStaffAssignmentDTO() {
    }

    public String getShiftId() {
        return shiftId;
    }

    public void setShiftId(String shiftId) {
        this.shiftId = shiftId;
    }

    public String getGateId() {
        return gateId;
    }

    public void setGateId(String gateId) {
        this.gateId = gateId;
    }

    public Instant getShiftStart() {
        return shiftStart;
    }

    public void setShiftStart(Instant shiftStart) {
        this.shiftStart = shiftStart;
    }

    public Instant getShiftEnd() {
        return shiftEnd;
    }

    public void setShiftEnd(Instant shiftEnd) {
        this.shiftEnd = shiftEnd;
    }
}
