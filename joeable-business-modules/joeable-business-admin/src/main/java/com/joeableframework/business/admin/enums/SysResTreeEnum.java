package com.joeableframework.business.admin.enums;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public enum SysResTreeEnum {

    WEBSITE("website"),
    PDA("pda");

    private final String code;
    private final String rootParentId;

    SysResTreeEnum(String code) {
        this.code = code;
        try {
            byte[] digest = MessageDigest.getInstance("MD5").digest(code.getBytes(StandardCharsets.UTF_8));
            this.rootParentId = HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("MD5 is required to derive resource tree root IDs", exception);
        }
    }

    public String getCode() {
        return code;
    }

    public String getRootParentId() {
        return rootParentId;
    }
}
