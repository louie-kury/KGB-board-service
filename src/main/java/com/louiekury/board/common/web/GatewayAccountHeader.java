package com.louiekury.board.common.web;

import com.louiekury.board.common.UuidFormat;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.server.ResponseStatusException;

public final class GatewayAccountHeader {
    private static final Pattern ACCOUNT_UUID = Pattern.compile(UuidFormat.REGEX);

    private GatewayAccountHeader() {
    }

    public static void require(WebRequest webRequest) {
        String[] accountHeaderValues = webRequest.getHeaderValues("X-Account-Id");
        if (accountHeaderValues == null || accountHeaderValues.length != 1
                || !ACCOUNT_UUID.matcher(accountHeaderValues[0]).matches()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
    }
}
