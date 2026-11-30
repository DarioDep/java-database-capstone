package com.project.back_end.DTO;

public class Login {

    private String identifier;
    private String email;
    private String password;

    public Login() {
    }

    public String getIdentifier() {
        return identifier != null ? identifier : email;
    }

    public void setIdentifier(String identifier) {
        this.identifier = identifier;
        if (this.email == null) {
            this.email = identifier;
        }
    }

    public String getEmail() {
        return email != null ? email : identifier;
    }

    public void setEmail(String email) {
        this.email = email;
        if (this.identifier == null) {
            this.identifier = email;
        }
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}