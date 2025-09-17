package com.kintara.auth.adapter.in.graphql.types;

import org.eclipse.microprofile.graphql.Type;
import org.eclipse.microprofile.graphql.Name;
import org.eclipse.microprofile.graphql.Description;

/**
 * GraphQL type representing user information
 */
@Type("User")
@Name("User")
@Description("User information returned after authentication")
public class UserType {

    private String userId;
    private String email;
    private String firstName;
    private String lastName;

    public UserType() {}

    public UserType(String userId, String email, String firstName, String lastName) {
        this.userId = userId;
        this.email = email;
        this.firstName = firstName;
        this.lastName = lastName;
    }

    @Description("Unique user identifier")
    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    @Description("User's email address")
    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    @Description("User's first name")
    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    @Description("User's last name")
    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }
}