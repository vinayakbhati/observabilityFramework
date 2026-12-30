package com.example.observability.config;

import com.example.observability.aop.AutoTraceAspect;
import com.example.observability.core.InfoSummarizer;
import com.example.observability.core.LogSummaryPublisher;
import com.example.observability.core.SummaryPublisher;
import com.example.observability.external.RestCallInterceptor;
import com.example.observability.web.ObservabilityFilter;
import org.springframework.aop.aspectj.AspectJExpressionPointcutAdvisor;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurationPackages;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.boot.web.client.RestTemplateCustomizer;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;
import org.springframework.core.env.Environment;

import java.util.List;

/** Switches tracing on when this library is on the classpath. No code is needed in the application. */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnProperty(prefix = "observability", name = "enabled", matchIfMissing = true)
@EnableConfigurationProperties(ObservabilityProperties.class)
public class ObservabilityAutoConfiguration {

    private static final String SPRING_COMPONENTS =
            "(@within(org.springframework.web.bind.annotation.RestController)"
                    + " || @within(org.springframework.stereotype.Controller)"
                    + " || @within(org.springframework.stereotype.Service)"
                    + " || @within(org.springframework.stereotype.Repository)"
                    + " || @within(org.springframework.stereotype.Component))";

    /** Static, so that Spring can create it before the beans that it wraps. */
    @Bean
    static AspectJExpressionPointcutAdvisor autoTraceAdvisor(BeanFactory beanFactory, Environment environment) {
        String basePackage = environment.getProperty("observability.base-package");
        if (basePackage == null || basePackage.isBlank()) {
            basePackage = AutoConfigurationPackages.get(beanFactory).get(0);
        }
        AspectJExpressionPointcutAdvisor advisor = new AspectJExpressionPointcutAdvisor();
        advisor.setExpression("within(" + basePackage + "..*) && " + SPRING_COMPONENTS);
        advisor.setAdvice(new AutoTraceAspect());
        return advisor;
    }

    @Bean
    LogSummaryPublisher logSummaryPublisher() {
        return new LogSummaryPublisher(new InfoSummarizer());
    }

    @Bean
    FilterRegistrationBean<ObservabilityFilter> observabilityFilter(List<SummaryPublisher> publishers,
                                                                    ObservabilityProperties properties) {
        FilterRegistrationBean<ObservabilityFilter> registration =
                new FilterRegistrationBean<>(new ObservabilityFilter(publishers, properties.excludePaths()));
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE + 10);
        return registration;
    }

    @Bean
    RestTemplateCustomizer observabilityRestTemplateCustomizer() {
        return restTemplate -> restTemplate.getInterceptors().add(new RestCallInterceptor());
    }

    @Bean
    RestClientCustomizer observabilityRestClientCustomizer() {
        return builder -> builder.requestInterceptor(new RestCallInterceptor());
    }
}
