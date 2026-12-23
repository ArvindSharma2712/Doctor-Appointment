package com.prescripto.util;

import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import javax.servlet.annotation.WebListener;

@WebListener
public class AppStartupListener implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        System.out.println("[Prescripto] Initializing database migrations...");
        DatabaseMigration.runMigrations();
        ReminderScheduler.start();
        System.out.println("[Prescripto] Startup complete (timezone=" + AppConfig.TIMEZONE_ID + ").");
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        System.out.println("[Prescripto] Shutting down reminder scheduler and connection pool...");
        ReminderScheduler.stop();
        DBConnection.shutdown();
    }
}
