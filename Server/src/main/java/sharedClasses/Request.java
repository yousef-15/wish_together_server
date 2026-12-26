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
public class Request implements Serializable {

    private static final long serialVersionUID = 1L;

    private long requestId;
    private String type;
    private Object data;
    
    public Request(long requestId, String type, Object data) {
        this.requestId = requestId;
        this.type = type;
        this.data = data;
    }
    
    public Request(String type, Object data) {
        this(0,type,data);
    }

    public String getType() {
        return type;
    }

    public Object getData() {
        return data;
    }

    public long getRequestId() {
        return requestId;
    }
    
}
