package com.wagyu.ui;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

@SpringBootApplication(scanBasePackages = "com.wagyu")
public class WagyuSpringApp {

    private ConfigurableApplicationContext context;

    public static WagyuSpringApp run(String[] args) {
        WagyuSpringApp app = new WagyuSpringApp();
        app.context = SpringApplication.run(WagyuSpringApp.class, args);
        return app;
    }

    public ConfigurableApplicationContext getApplicationContext() {
        return context;
    }

    public void close() {
        if (context != null) context.close();
    }
}
