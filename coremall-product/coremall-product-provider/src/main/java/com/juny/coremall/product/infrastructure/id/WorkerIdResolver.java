package com.juny.coremall.product.infrastructure.id;

public final class WorkerIdResolver {

    private WorkerIdResolver() {}

    public static long resolve() {
        String prop = System.getProperty("mall.id.worker-id");
        if (prop != null && !prop.isBlank()) {
            return parseAndValidate(prop.trim(), "system property");
        }
        String env = System.getenv("WORKER_ID");
        if (env != null && !env.isBlank()) {
            return parseAndValidate(env.trim(), "env WORKER_ID");
        }
        String podName = System.getenv("POD_NAME");
        if (podName != null && podName.contains("-")) {
            String suffix = podName.substring(podName.lastIndexOf('-') + 1);
            if (suffix.matches("\\d+")) {
                return parseAndValidate(suffix, "POD_NAME");
            }
        }
        throw new IllegalStateException(
                "cannot resolve workerId from system property, WORKER_ID, or POD_NAME");
    }

    private static long parseAndValidate(String value, String source) {
        long id;
        try {
            id = Long.parseLong(value);
        } catch (NumberFormatException e) {
            throw new IllegalStateException("invalid workerId from " + source + ": " + value, e);
        }
        if (id < 0 || id > 1023) {
            throw new IllegalStateException(
                    "workerId from " + source + " out of range [0,1023]: " + id);
        }
        return id;
    }
}