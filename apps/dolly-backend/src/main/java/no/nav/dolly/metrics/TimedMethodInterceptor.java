package no.nav.dolly.metrics;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.RequiredArgsConstructor;
import org.aopalliance.intercept.MethodInterceptor;
import org.aopalliance.intercept.MethodInvocation;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.io.Serializable;
import java.util.Arrays;

@Component
@RequiredArgsConstructor
public class TimedMethodInterceptor implements MethodInterceptor, Serializable {
    private final transient ObjectProvider<MeterRegistry> registryProvider;

    @Override
    public Object invoke(MethodInvocation mi) throws Throwable {
        MeterRegistry registry = registryProvider.getObject();
        Timer.Sample sample = Timer.start(registry);

        boolean success = true;
        try {
            return mi.proceed();
        } catch (Throwable e) {
            success = false;
            throw e;
        } finally {
            Timed timed = findAnnotation(mi);
            sample.stop(Timer.builder(timed.name())
                    .tags(addAdditionalTags(timed.tags(), success))
                    .publishPercentileHistogram()
                    .register(registry));
        }
    }

    private String[] addAdditionalTags(String[] suppliedTags, boolean success) {
        String[] finalTags = Arrays.copyOf(suppliedTags, suppliedTags.length + 2);

        finalTags[finalTags.length - 2] = "status";
        finalTags[finalTags.length - 1] = success ? "success" : "failure";

        return finalTags;
    }

    private Timed findAnnotation(MethodInvocation mi) {
        return mi.getMethod().getAnnotation(Timed.class);
    }
}
