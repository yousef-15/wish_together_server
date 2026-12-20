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
public class RegisterRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private User user;

    public RegisterRequest(User user) {
        this.user = user;
    }

    public User getUser() {
        return user;
    }
}
