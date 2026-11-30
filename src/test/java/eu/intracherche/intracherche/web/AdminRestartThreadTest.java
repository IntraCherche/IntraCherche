package eu.intracherche.intracherche.web;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class AdminRestartThreadTest {

    @Test
    void keepsTheJvmAliveEvenWhenStartedFromADaemonThread() throws InterruptedException {
        // Tomcat's request threads are daemons, and a new thread inherits that.
        AtomicBoolean daemon = new AtomicBoolean(true);
        Thread request = new Thread(() -> daemon.set(AdminConfigCheckController.restartThread(() -> {}).isDaemon()));
        request.setDaemon(true);
        request.start();
        request.join();
        assertFalse(daemon.get());
    }
}
