package com.juny.coremall.comm.autoconfigure;

import com.juny.coremall.comm.jwt.JwtTokenProvider;
import com.juny.coremall.comm.jwt.JwtVerifier;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * JwtAutoConfiguration 条件装配测试。
 * 覆盖：无配置不装配、仅验签、签发+验签三种场景。
 * Created by jun.Y on 2026/12/15
 */
class JwtAutoConfigurationTest {

    private static final String SECRET = "auto-config-secret-must-be-at-least-32-bytes!!";

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(JwtAutoConfiguration.class));

    @Test
    void noSecretMeansNoJwtBeans() {
        // 模拟 product-provider：未声明 coremall.auth.jwt-secret
        runner.run(context -> {
            assertThat(context).doesNotHaveBean(JwtVerifier.class);
            assertThat(context).doesNotHaveBean(JwtTokenProvider.class);
        });
    }

    @Test
    void secretOnlyCreatesVerifierButNotProvider() {
        // 模拟 BFF 验签侧：只有密钥，未开启签发
        runner.withPropertyValues("coremall.auth.jwt-secret=" + SECRET)
                .run(context -> {
                    assertThat(context).hasSingleBean(JwtVerifier.class);
                    assertThat(context).doesNotHaveBean(JwtTokenProvider.class);
                });
    }

    @Test
    void enabledFlagAlsoCreatesTokenProvider() {
        // 模拟 coremall-auth 签发侧
        runner.withPropertyValues(
                        "coremall.auth.jwt-secret=" + SECRET,
                        "coremall.auth.jwt.enabled=true",
                        "coremall.auth.jwt-issuer=mall-auth",
                        "coremall.auth.jwt-expiration-minutes=60")
                .run(context -> {
                    assertThat(context).hasSingleBean(JwtVerifier.class);
                    assertThat(context).hasSingleBean(JwtTokenProvider.class);
                    assertThat(context.getBean(JwtTokenProvider.class).getExpiresInSeconds())
                            .isEqualTo(3600L);
                });
    }

    @Test
    void userDefinedBeansTakePrecedence() {
        JwtVerifier custom = new JwtVerifier(SECRET, "mall-auth");
        runner.withPropertyValues("coremall.auth.jwt-secret=" + SECRET)
                .withBean(JwtVerifier.class, () -> custom)
                .run(context -> assertThat(context.getBean(JwtVerifier.class)).isSameAs(custom));
    }
}
