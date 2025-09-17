package com.kintara.auth.adapter.in.graphql.types;

import org.eclipse.microprofile.graphql.Type;
import org.eclipse.microprofile.graphql.Name;
import org.eclipse.microprofile.graphql.Description;

/**
 * GraphQL payload type for logout responses
 */
@Type("LogoutPayload")
@Name("LogoutPayload")
@Description("Logout response payload")
public class LogoutPayload {

    private boolean success;
    private String message;
    private String error;

    public LogoutPayload() {}

    public LogoutPayload(boolean success, String message, String error) {
        this.success = success;
        this.message = message;
        this.error = error;
    }

    public static LogoutPayload success(String message) {
        return new LogoutPayload(true, message, null);
    }

    public static LogoutPayload error(String error) {
        return new LogoutPayload(false, null, error);
    }

    @Description("Whether the logout was successful")
    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    @Description("Success message")
    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    @Description("Error message if logout failed")
    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }
}