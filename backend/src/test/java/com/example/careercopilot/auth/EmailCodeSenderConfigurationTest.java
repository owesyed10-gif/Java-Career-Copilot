package com.example.careercopilot.auth;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

class EmailCodeSenderConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
        .withUserConfiguration(EmailCodeSenderConfiguration.class);

    @Test
    void registersFallbackWhenNoEmailProviderIsEnabled() {
        contextRunner.run(context -> {
            assertThat(context).hasSingleBean(EmailCodeSender.class);
            assertThat(context.getBean(EmailCodeSender.class))
                .isInstanceOf(UnavailableEmailCodeSender.class);
        });
    }

    @Test
    void registersDevSenderWhenDevelopmentEmailIsEnabled() {
        contextRunner
            .withUserConfiguration(DevEmailCodeSender.class)
            .withPropertyValues("app.email.dev-log.enabled=true")
            .run(context -> {
                assertThat(context).hasSingleBean(EmailCodeSender.class);
                assertThat(context.getBean(EmailCodeSender.class))
                    .isInstanceOf(DevEmailCodeSender.class);
            });
    }
}
