/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package sharedClasses;

import java.io.Serializable;

/**
 *
 * @author HP
 */
public class Response implements Serializable {

    private static final long serialVersionUID = 1L;

    private long requestId;
    private String status;
    private Object data;

    public Response(long requestId, String status, Object data) {
        this.requestId = requestId;
        this.status = status;
        this.data = data;
    }
    
    public Response(String status, Object data) {
        this(0,status,data);
    }

    public String getStatus() {
        return status;
    }

    public Object getData() {
        return data;
    }

    public long getRequestId() {
        return requestId;
    }
    
}
