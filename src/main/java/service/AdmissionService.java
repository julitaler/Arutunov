package service;

import entity.*;
import jakarta.persistence.*;
import java.util.*;
import java.util.stream.Collectors;

public class AdmissionService {

    public Faculty createFaculty(String name, int planSize, int passingScore) {
        EntityManager em = null;
        try {
            em = EntityManagerHelper.getEntityManager();
            em.getTransaction().begin();
            Faculty f = new Faculty();
            f.setName(name);
            f.setPlanSize(planSize);
            f.setPassingScore(passingScore);
            em.persist(f);
            em.getTransaction().commit();
            return f;
        } catch (Exception e) {
            if (em != null && em.getTransaction().isActive()) em.getTransaction().rollback();
            throw e;
        } finally {
            if (em != null && em.isOpen()) em.close();
        }
    }

    public List<Faculty> getAllFaculties() {
        EntityManager em = null;
        try {
            em = EntityManagerHelper.getEntityManager();
            return em.createQuery("SELECT f FROM Faculty f ORDER BY f.id", Faculty.class).getResultList();
        } finally {
            if (em != null && em.isOpen()) em.close();
        }
    }

    public Applicant registerApplicant(String fullName, int certificateScore, long facultyId) {
        EntityManager em = null;
        try {
            em = EntityManagerHelper.getEntityManager();
            em.getTransaction().begin();
            Faculty f = em.find(Faculty.class, facultyId);
            if (f == null) throw new IllegalArgumentException("Факультет не найден");

            Applicant a = new Applicant();
            a.setFullName(fullName);
            a.setCertificateScore(certificateScore);
            a.setFaculty(f);
            em.persist(a);
            em.getTransaction().commit();
            return a;
        } catch (Exception e) {
            if (em != null && em.getTransaction().isActive()) em.getTransaction().rollback();
            throw e;
        } finally {
            if (em != null && em.isOpen()) em.close();
        }
    }

    public void addExamScore(long applicantId, String subject, int score) {
        EntityManager em = null;
        try {
            em = EntityManagerHelper.getEntityManager();
            em.getTransaction().begin();
            Applicant a = em.find(Applicant.class, applicantId);
            if (a == null) throw new IllegalArgumentException("Абитуриент не найден");

            ExamScore es = new ExamScore();
            es.setSubject(subject);
            es.setScore(score);
            es.setApplicant(a);
            a.getExamScores().add(es);

            int cert = a.getCertificateScore() != null ? a.getCertificateScore() : 0;
            int examSum = a.getExamScores().stream().mapToInt(ExamScore::getScore).sum();
            a.setTotalScore(cert + examSum);

            em.merge(a);
            em.getTransaction().commit();
        } catch (Exception e) {
            if (em != null && em.getTransaction().isActive()) em.getTransaction().rollback();
            throw e;
        } finally {
            if (em != null && em.isOpen()) em.close();
        }
    }

    public List<Applicant> getAllApplicants() {
        EntityManager em = null;
        try {
            em = EntityManagerHelper.getEntityManager();
            return em.createQuery("SELECT a FROM Applicant a ORDER BY a.totalScore DESC", Applicant.class).getResultList();
        } finally {
            if (em != null && em.isOpen()) em.close();
        }
    }

    // ✅ ИСПРАВЛЕННЫЙ МЕТОД ЗАЧИСЛЕНИЯ
    public String finalizeAdmission(long facultyId) {
        EntityManager em = null;
        try {
            em = EntityManagerHelper.getEntityManager();
            em.getTransaction().begin();

            Faculty f = em.find(Faculty.class, facultyId);
            if (f == null) throw new IllegalArgumentException("Факультет не найден");

            // 1. Получаем всех абитуриентов со статусом PENDING
            List<Applicant> candidates = em.createQuery(
                    "SELECT a FROM Applicant a WHERE a.faculty.id = :fid AND a.status = 'PENDING'",
                    Applicant.class).setParameter("fid", facultyId).getResultList();

            int passingScore = f.getPassingScore();
            int plan = f.getPlanSize();
            List<Applicant> passed = new ArrayList<>();

            // 2. ПЕРЕСЧИТЫВАЕМ баллы на сервере, чтобы избежать рассинхрона с БД
            for (Applicant a : candidates) {
                int cert = a.getCertificateScore() != null ? a.getCertificateScore() : 0;
                int examSum = a.getExamScores().stream().mapToInt(ExamScore::getScore).sum();
                int total = cert + examSum;

                a.setTotalScore(total); // Обновляем в сущности перед сохранением

                if (total >= passingScore) {
                    passed.add(a);
                }
            }

            // 3. Сортируем по убыванию и оставляем только тех, кто влезает в план
            passed.sort((a1, a2) -> a2.getTotalScore().compareTo(a1.getTotalScore()));
            List<Applicant> admittedList = passed.stream().limit(plan).collect(Collectors.toList());
            Set<Long> admittedIds = admittedList.stream().map(Applicant::getId).collect(Collectors.toSet());

            // 4. Обновляем статусы у ВСЕХ кандидатов
            int admittedCount = 0;
            StringBuilder names = new StringBuilder();

            for (Applicant a : candidates) {
                if (admittedIds.contains(a.getId())) {
                    a.setStatus(Applicant.AdmissionStatus.ADMITTED);
                    admittedCount++;
                    names.append(a.getFullName()).append(", ");
                } else {
                    a.setStatus(Applicant.AdmissionStatus.NOT_ADMITTED);
                }
                em.merge(a);
            }

            if (names.length() > 0) names.setLength(names.length() - 2);

            em.getTransaction().commit();
            return "Зачислено: " + admittedCount + " из " + plan + " мест. " +
                    (admittedCount > 0 ? "Список: " + names.toString() : "Нет абитуриентов, набравших проходной балл.");

        } catch (Exception e) {
            if (em != null && em.getTransaction().isActive()) em.getTransaction().rollback();
            e.printStackTrace();
            throw e;
        } finally {
            if (em != null && em.isOpen()) em.close();
        }
    }
}