package service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

public class EntityManagerHelper {
    private static final EntityManagerFactory emf;

    static {
        try {
            System.out.println("=== Creating EntityManagerFactory ===");
            emf = Persistence.createEntityManagerFactory("admissionPU");
            System.out.println("=== EntityManagerFactory created successfully ===");
        } catch (Throwable ex) {
            System.err.println("=== Initial EntityManagerFactory creation failed: " + ex);
            throw new ExceptionInInitializerError(ex);
        }
    }

    public static EntityManager getEntityManager() {
        return emf.createEntityManager();
    }

    public static void close() {
        if (emf != null && emf.isOpen()) {
            emf.close();
        }
    }
}