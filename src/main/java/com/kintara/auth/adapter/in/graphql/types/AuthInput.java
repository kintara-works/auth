package com.kintara.auth.adapter.in.graphql.types;

import io.smallrye.graphql.api.Scalar;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.eclipse.microprofile.graphql.Input;
import org.eclipse.microprofile.graphql.Name;

/**
 * GraphQL input type for authentication operations
 */
@Input("AuthInput")
@Name("AuthInput")
public class AuthInput {

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 8, max = 128, message = "Password must be between 8 and 128 characters")
    private String password;

    private DeviceInfoInput deviceInfo;

    public AuthInput() {}

    public AuthInput(String email, String password, DeviceInfoInput deviceInfo) {
        this.email = email;
        this.password = password;
        this.deviceInfo = deviceInfo;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public DeviceInfoInput getDeviceInfo() {
        return deviceInfo;
    }

    public void setDeviceInfo(DeviceInfoInput deviceInfo) {
        this.deviceInfo = deviceInfo;
    }
}