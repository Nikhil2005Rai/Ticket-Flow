package com.example.demo.auth;

import java.text.ParseException;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

@Component
public class SessionCookie {

	static final String NAME = "tf_token";
	private static final Duration LIFETIME = Duration.ofHours(8);

	private final MACSigner signer;
	private final MACVerifier verifier;
	private final boolean secure;

	SessionCookie(@Value("${app.jwt-secret}") String secret,
			@Value("${app.cookie-secure}") boolean secure) throws JOSEException {
		byte[] key = secret.getBytes();
		if (secret.isBlank() || key.length < 32) {
			throw new IllegalArgumentException("JWT_SECRET must be at least 32 bytes");
		}
		signer = new MACSigner(key);
		verifier = new MACVerifier(key);
		this.secure = secure;
	}

	ResponseCookie issue(long userId) throws JOSEException {
		var claims = new JWTClaimsSet.Builder()
				.subject(Long.toString(userId))
				.expirationTime(Date.from(Instant.now().plus(LIFETIME)))
				.build();
		var token = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
		token.sign(signer);
		return cookie(token.serialize(), LIFETIME);
	}

	Long readUserId(String value) {
		try {
			SignedJWT token = SignedJWT.parse(value);
			if (!JWSAlgorithm.HS256.equals(token.getHeader().getAlgorithm())) return null;
			if (!token.verify(verifier)) return null;

			JWTClaimsSet claims = token.getJWTClaimsSet();
			Date expirtyTime = claims.getExpirationTime();
			if (expirtyTime == null || !expirtyTime.toInstant().isAfter(Instant.now())) return null;
			return Long.valueOf(claims.getSubject());
		} catch (Exception ex) {
			return null;
		}
	}

	ResponseCookie clear() {
		return cookie("", Duration.ZERO);
	}

	private ResponseCookie cookie(String value, Duration age) {
		return ResponseCookie.from(NAME, value).httpOnly(true).secure(secure)
				.sameSite("Lax").path("/").maxAge(age).build();
	}
}
