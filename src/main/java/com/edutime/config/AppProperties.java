package com.edutime.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Strongly typed application configuration properties bound from application.properties
 * and environment variables.
 */
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private Attendance attendance = new Attendance();
    private Bootstrap bootstrap = new Bootstrap();
    private Demo demo = new Demo();

    public Attendance getAttendance() {
        return attendance;
    }

    public void setAttendance(Attendance attendance) {
        this.attendance = attendance;
    }

    public Bootstrap getBootstrap() {
        return bootstrap;
    }

    public void setBootstrap(Bootstrap bootstrap) {
        this.bootstrap = bootstrap;
    }

    public Demo getDemo() {
        return demo;
    }

    public void setDemo(Demo demo) {
        this.demo = demo;
    }

    public static class Attendance {
        private double minimumPercentage = 75.0;
        private boolean countLateAsPresent = true;

        public double getMinimumPercentage() {
            return minimumPercentage;
        }

        public void setMinimumPercentage(double minimumPercentage) {
            this.minimumPercentage = minimumPercentage;
        }

        public boolean isCountLateAsPresent() {
            return countLateAsPresent;
        }

        public void setCountLateAsPresent(boolean countLateAsPresent) {
            this.countLateAsPresent = countLateAsPresent;
        }
    }

    public static class Bootstrap {
        private String adminEmail = "";
        private String adminPassword = "";
        private String adminName = "System Administrator";

        public String getAdminEmail() {
            return adminEmail;
        }

        public void setAdminEmail(String adminEmail) {
            this.adminEmail = adminEmail;
        }

        public String getAdminPassword() {
            return adminPassword;
        }

        public void setAdminPassword(String adminPassword) {
            this.adminPassword = adminPassword;
        }

        public String getAdminName() {
            return adminName;
        }

        public void setAdminName(String adminName) {
            this.adminName = adminName;
        }
    }

    public static class Demo {
        private boolean enabled = false;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }
    }
}
