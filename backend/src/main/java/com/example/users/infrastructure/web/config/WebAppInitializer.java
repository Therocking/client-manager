package com.example.users.infrastructure.web.config;

import com.example.users.infrastructure.persistence.config.PersistenceConfig;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletRegistration;
import org.glassfish.jersey.servlet.ServletContainer;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.web.WebApplicationInitializer;
import org.springframework.web.context.ContextLoaderListener;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.filter.DelegatingFilterProxy;

import java.util.EnumSet;

// Runs before jersey-spring6's own initializer, which would create a second root context from applicationContext.xml.
@Order(Ordered.HIGHEST_PRECEDENCE)
public class WebAppInitializer implements WebApplicationInitializer {

    @Override
    public void onStartup(ServletContext servletContext) {
        // jersey-spring6 skips its context creation when this parameter is already set.
        servletContext.setInitParameter("contextConfigLocation", PersistenceConfig.class.getName());
        AnnotationConfigWebApplicationContext rootContext = new AnnotationConfigWebApplicationContext();
        servletContext.addListener(new ContextLoaderListener(rootContext));

        servletContext.addFilter("corsFilter", DelegatingFilterProxy.class)
                .addMappingForUrlPatterns(EnumSet.of(DispatcherType.REQUEST), false, "/api/*");

        ServletRegistration.Dynamic jersey = servletContext.addServlet("jersey", ServletContainer.class);
        jersey.setInitParameter("jakarta.ws.rs.Application", JerseyConfig.class.getName());
        jersey.setLoadOnStartup(1);
        jersey.addMapping("/api/*");
    }
}
