package pe.msbaek.tmpl.config;

import com.p6spy.engine.spy.P6DataSource;
import javax.sql.DataSource;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.stereotype.Component;

/**
 * Wraps the auto-configured DataSource with p6spy so that every statement is logged.
 * The starter (com.github.gavlyukovskiy) does not auto-configure on Spring Boot 4,
 * hence this explicit decoration.
 */
@Component
public class P6SpyDataSourceDecorator implements BeanPostProcessor {

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
        if (bean instanceof DataSource dataSource && !(bean instanceof P6DataSource)) {
            return new P6DataSource(dataSource);
        }
        return bean;
    }
}
