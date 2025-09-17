package com.kintara.auth.adapter.in.graphql.util;

import com.kintara.auth.adapter.in.graphql.types.*;
import com.kintara.auth.adapter.in.rest.dto.*;
import com.kintara.auth.application.usecase.DeviceInfo;

/**
 * Utility class for mapping between GraphQL types and domain objects
 */
public class GraphQLMapper {

    private GraphQLMapper() {
        // Utility class
    }

    /**
     * Convert GraphQL DeviceInfoInput to domain DeviceInfo
     */
    public static DeviceInfo toDomainDeviceInfo(DeviceInfoInput input) {
        if (input == null) {
            return null;
        }
        return new DeviceInfo(
            input.getDeviceId(),
            input.getUserAgent(),
            input.getIpAddress()
        );
    }

    /**
     * Convert domain UserDto to GraphQL UserType
     */
    public static UserType toGraphQLUserType(UserDto userDto) {
        if (userDto == null) {
            return null;
        }
        return new UserType(
            userDto.userId(),
            userDto.email(),
            userDto.firstName(),
            userDto.lastName()
        );
    }

    /**
     * Convert GraphQL AuthInput to REST LoginRequest for reuse
     */
    public static LoginRequest toLoginRequest(AuthInput input) {
        DeviceInfoDto deviceInfoDto = null;
        if (input.getDeviceInfo() != null) {
            deviceInfoDto = new DeviceInfoDto(
                input.getDeviceInfo().getDeviceId(),
                input.getDeviceInfo().getUserAgent(),
                input.getDeviceInfo().getIpAddress()
            );
        }

        return new LoginRequest(
            input.getEmail(),
            input.getPassword(),
            deviceInfoDto
        );
    }

    /**
     * Convert REST AuthResponse to GraphQL AuthPayload
     */
    public static AuthPayload toGraphQLAuthPayload(AuthResponse response) {
        if (response == null) {
            return null;
        }

        UserType userType = null;
        if (response.user() != null) {
            userType = new UserType(
                response.user().userId(),
                response.user().email(),
                response.user().firstName(),
                response.user().lastName()
            );
        }

        return new AuthPayload(
            response.error() == null,
            response.accessToken(),
            response.refreshToken(),
            response.expiresIn(),
            response.tokenType(),
            userType,
            response.error()
        );
    }

    /**
     * Create successful AuthPayload from individual components
     */
    public static AuthPayload createSuccessAuthPayload(String accessToken, String refreshToken,
                                                      int expiresIn, String userId, String email,
                                                      String firstName, String lastName) {
        UserType userType = new UserType(userId, email, firstName, lastName);
        return AuthPayload.success(accessToken, refreshToken, expiresIn, userType);
    }

    /**
     * Create error AuthPayload with message
     */
    public static AuthPayload createErrorAuthPayload(String error) {
        return AuthPayload.error(error);
    }

    /**
     * Create successful TokenValidationPayload
     */
    public static TokenValidationPayload createSuccessTokenValidationPayload(String userId, String email) {
        return TokenValidationPayload.success(userId, email);
    }

    /**
     * Create error TokenValidationPayload with message
     */
    public static TokenValidationPayload createErrorTokenValidationPayload(String error) {
        return TokenValidationPayload.error(error);
    }
}