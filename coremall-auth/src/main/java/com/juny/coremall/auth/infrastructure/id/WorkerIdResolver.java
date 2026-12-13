package com.juny.coremall.auth.infrastructure.id;


/**
 *
 * Created by jun.Y on 2026/12/13
 */
public class WorkerIdResolver {

    private WorkerIdResolver() {
    }

    public static long resolve(long baseWorkerId) {
        String env = System.getenv("WORKER_ID");
        if (env != null && !env.isBlank()) {
            return Long.parseLong(env.trim());
        }
        String podName = System.getenv("POD_NAME");
        if (podName != null && podName.contains("-")) {
            String suffix = podName.substring(podName.lastIndexOf('-' ) + 1);
            if (suffix.matches("\\d+")) {
                return baseWorkerId + Long.parseLong(suffix);
            }
        }
        return baseWorkerId;
    }
}