package com.kintara.auth.adapter.in.rest;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.util.List;
import java.util.Map;

@Path("/.well-known")
@ApplicationScoped
@Tag(name = "JWKS", description = "JSON Web Key Set endpoints")
public class JWKSController {

    @GET
    @Path("/jwks.json")
    @Produces(MediaType.APPLICATION_JSON)
    @Operation(summary = "Get JSON Web Key Set")
    @APIResponse(responseCode = "200", description = "JWKS retrieved successfully")
    public Response getJWKS() {
        // In a real implementation, this would fetch actual public keys from Vault
        // and convert them to JWK format
        Map<String, Object> jwks = Map.of(
            "keys", List.of(
                Map.of(
                    "kty", "RSA",
                    "use", "sig",
                    "kid", "auth-key-1",
                    "alg", "RS256",
                    "n", "placeholder_modulus",
                    "e", "AQAB"
                )
            )
        );

        return Response.ok(jwks)
            .header("Cache-Control", "public, max-age=900") // 15 minutes
            .build();
    }
}