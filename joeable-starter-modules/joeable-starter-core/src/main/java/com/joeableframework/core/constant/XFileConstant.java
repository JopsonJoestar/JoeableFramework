package com.joeableframework.core.constant;

import java.nio.file.Path;

public final class XFileConstant {

    private static final Path FILE_ROOT_DIRECTORY = Path.of("uploads");

    public static final Path PUBLIC_FILE_DIRECTORY = FILE_ROOT_DIRECTORY.resolve("public");
    public static final Path PRIVATE_FILE_DIRECTORY = FILE_ROOT_DIRECTORY.resolve("private");
    public static final String DEFAULT_LOCAL_PLATFORM = "joeable-local-plus";

    private XFileConstant() {
    }
}
