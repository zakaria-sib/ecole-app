package ma.emsi.ecole.web;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import ma.emsi.ecole.util.DataSeeder;
import ma.emsi.ecole.util.JpaUtil;

import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Collections;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Cycle de vie de l'application :
 * démarrage -> création de l'EntityManagerFactory + données de démo ; arrêt -> fermeture propre.
 */
@WebListener
public class DemarrageListener implements ServletContextListener {

    private static final Logger LOG = Logger.getLogger(DemarrageListener.class.getName());

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        LOG.info("Démarrage : initialisation JPA (unité " + JpaUtil.UNITE_PRODUCTION + ")");
        // Une exception ici empêche l'application de démarrer : on préfère échouer tôt et clairement
        JpaUtil.init();
        new DataSeeder().peuplerSiVide();
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        LOG.info("Arrêt : fermeture de l'EntityManagerFactory");
        JpaUtil.close();
        desenregistrerPilotesJdbc();
    }

    /** Évite la fuite mémoire signalée par Tomcat au redéploiement (pilote JDBC chargé par le war). */
    private void desenregistrerPilotesJdbc() {
        ClassLoader chargeurAppli = Thread.currentThread().getContextClassLoader();
        Collections.list(DriverManager.getDrivers()).stream()
                .filter(pilote -> pilote.getClass().getClassLoader() == chargeurAppli)
                .forEach(this::desenregistrer);
    }

    private void desenregistrer(Driver pilote) {
        try {
            DriverManager.deregisterDriver(pilote);
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Impossible de désenregistrer le pilote " + pilote, e);
        }
    }
}
