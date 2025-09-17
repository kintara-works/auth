package com.kintara.auth.adapter.in.graphql.types;

import org.eclipse.microprofile.graphql.Input;
import org.eclipse.microprofile.graphql.Name;

/**
 * GraphQL input type for device information
 */
@Input("DeviceInfoInput")
@Name("DeviceInfoInput")
public class DeviceInfoInput {

    private String deviceId;
    private String userAgent;
    private String ipAddress;

    public DeviceInfoInput() {}

    public DeviceInfoInput(String deviceId, String userAgent, String ipAddress) {
        this.deviceId = deviceId;
        this.userAgent = userAgent;
        this.ipAddress = ipAddress;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public void setDeviceId(String deviceId) {
        this.deviceId = deviceId;
    }

    public String getUserAgent() {
        return userAgent;
    }

    public void setUserAgent(String userAgent) {
        this.userAgent = userAgent;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }
}