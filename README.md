# Технический анализ проекта "Система Приемная Комиссия"

Проект представляет собой полнофункциональную веб-систему для автоматизации работы приемной комиссии учебного заведения. Реализована на стеке Jakarta EE 10 + Hibernate с использованием архитектуры REST API.

## Оглавление

1. [Entity-классы](#1-entity-классы)
2. [Структура базы данных](#2-структура-базы-данных)
3. [Архитектура приложения](#3-архитектура-приложения)
4. [Шаблоны проектирования GoF](#4-шаблоны-проектирования-gof)
5. [Технологический стек](#5-технологический-стек)
6. [Бизнес-логика](#6-бизнес-логика)
7. [Примеры кода](#7-примеры-кода)
8. [Диаграммы](#8-диаграммы)

---

## 1. ENTITY-КЛАССЫ

### 1.1 Applicant (Абитуриент)
**Файл:** `src/main/java/entity/Applicant.java`

| Поле | Тип данных | Аннотации JPA | Описание |
|------|------------|---------------|----------|
| id | Long | @Id, @GeneratedValue(strategy = GenerationType.IDENTITY) | Первичный ключ |
| fullName | String | @Column(name = "full_name", nullable = false) | ФИО абитуриента |
| certificateScore | Integer | @Column(name = "certificate_score") | Балл аттестата (0-100) |
| totalScore | Integer | @Column(name = "total_score") | Общая сумма баллов |
| status | AdmissionStatus (enum) | @Enumerated(EnumType.STRING) | Статус: PENDING, ADMITTED, NOT_ADMITTED |
| faculty | Faculty | @ManyToOne(fetch = FetchType.EAGER), @JoinColumn(name = "faculty_id", nullable = false) | Связь с факультетом |
| examScores | List<ExamScore> | @OneToMany(mappedBy = "applicant", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER) | Список оценок по предметам |

**Enum AdmissionStatus:** 
- `PENDING` — ожидание решения
- `ADMITTED` — зачислен
- `NOT_ADMITTED` — не зачислен

### 1.2 Faculty (Факультет)
**Файл:** `src/main/java/entity/Faculty.java`

| Поле | Тип данных | Аннотации JPA | Описание |
|------|------------|---------------|----------|
| id | Long | @Id, @GeneratedValue(strategy = GenerationType.IDENTITY) | Первичный ключ |
| name | String | @Column(unique = true, nullable = false) | Название факультета |
| planSize | Integer | @Column(name = "plan_size", nullable = false) | План набора (количество мест) |
| passingScore | Integer | @Column(name = "passing_score", nullable = false) | Проходной балл (минимальный) |

### 1.3 ExamScore (Оценка по предмету)
**Файл:** `src/main/java/entity/ExamScore.java`

| Поле | Тип данных | Аннотации JPA | Описание |
|------|------------|---------------|----------|
| id | Long | @Id, @GeneratedValue(strategy = GenerationType.IDENTITY) | Первичный ключ |
| subject | String | @Column(name = "subject", nullable = false) | Название предмета |
| score | Integer | @Column(nullable = false) | Балл по предмету (0-100) |
| applicant | Applicant | @ManyToOne(fetch = FetchType.LAZY), @JoinColumn(name = "applicant_id", nullable = false), @JsonIgnore | Связь с абитуриентом |

### 1.4 Связи между сущностями

```
Faculty (1) ──────< (N) Applicant
                         │
                         │ (1)
                         │
                         ▼
                    (N) ExamScore
```

- **Faculty → Applicant:** Один факультет имеет много абитуриентов (One-to-Many)
- **Applicant → Faculty:** Каждый абитуриент относится к одному факультету (Many-to-One, EAGER)
- **Applicant → ExamScore:** У одного абитуриента может быть несколько оценок по предметам (One-to-Many, CASCADE_ALL)
- **ExamScore → Applicant:** Каждая оценка принадлежит одному абитуриенту (Many-to-One, LAZY, @JsonIgnore для предотвращения циклической сериализации)

---

## 2. СТРУКТУРА БАЗЫ ДАННЫХ

### 2.1 Таблицы и поля

#### Таблица `faculties`
| Поле | Тип данных | Ограничения | Описание |
|------|------------|-------------|----------|
| id | BIGINT | PRIMARY KEY, AUTO_INCREMENT | ID факультета |
| name | VARCHAR | UNIQUE, NOT NULL | Название |
| plan_size | INTEGER | NOT NULL | План набора |
| passing_score | INTEGER | NOT NULL | Проходной балл |

#### Таблица `applicants`
| Поле | Тип данных | Ограничения | Описание |
|------|------------|-------------|----------|
| id | BIGINT | PRIMARY KEY, AUTO_INCREMENT | ID абитуриента |
| full_name | VARCHAR | NOT NULL | ФИО |
| certificate_score | INTEGER | NULL | Балл аттестата |
| total_score | INTEGER | NULL | Общая сумма баллов |
| status | VARCHAR | DEFAULT 'PENDING' | Статус зачисления |
| faculty_id | BIGINT | FOREIGN KEY → faculties(id), NOT NULL | ID факультета |

#### Таблица `exam_scores`
| Поле | Тип данных | Ограничения | Описание |
|------|------------|-------------|----------|
| id | BIGINT | PRIMARY KEY, AUTO_INCREMENT | ID оценки |
| subject | VARCHAR | NOT NULL | Название предмета |
| score | INTEGER | NOT NULL | Балл |
| applicant_id | BIGINT | FOREIGN KEY → applicants(id), NOT NULL | ID абитуриента |

### 2.2 Первичные и внешние ключи

**Первичные ключи (PRIMARY KEY):**
- `faculties.id`
- `applicants.id`
- `exam_scores.id`

**Внешние ключи (FOREIGN KEY):**
- `applicants.faculty_id` → `faculties.id`
- `exam_scores.applicant_id` → `applicants.id`

### 2.3 СУБД
- **Тип:** H2 Database (встроенная in-memory БД)
- **URL подключения:** `jdbc:h2:mem:admission;DB_CLOSE_DELAY=-1`
- **Пользователь:** sa
- **Пароль:** (пустой)
- **Диалект Hibernate:** `org.hibernate.dialect.H2Dialect`

---

## 3. АРХИТЕКТУРА ПРИЛОЖЕНИЯ

### 3.1 Структура пакетов

```
src/main/java/
├── entity/           # JPA Entity классы
│   ├── Applicant.java
│   ├── Faculty.java
│   └── ExamScore.java
├── resource/         # REST контроллеры (JAX-RS)
│   ├── AdminResource.java
│   ├── ApplicantResource.java
│   └── FacultyResource.java
└── service/          # Бизнес-логика
    ├── AdmissionService.java
    └── EntityManagerHelper.java

src/main/resources/
└── META-INF/
    └── persistence.xml   # JPA конфигурация

src/main/webapp/
├── WEB-INF/
│   └── web.xml           # Servlet конфигурация
└── index.html            # UI (Vanilla JavaScript + CSS)
```

### 3.2 REST-контроллеры и эндпоинты

#### FacultyResource (`/api/faculties`)
| Метод | Путь | Описание | Параметры |
|-------|------|----------|-----------|
| GET | `/faculties` | Получить все факультеты | - |
| POST | `/faculties` | Создать факультет | Query: name, plan, passingScore |

#### ApplicantResource (`/api/applicants`)
| Метод | Путь | Описание | Параметры |
|-------|------|----------|-----------|
| POST | `/applicants` | Регистрация абитуриента | Body: {fullName, certificateScore, facultyId} |
| POST | `/applicants/{id}/scores` | Добавить оценку по предмету | Path: id, Body: {subject, score} |
| GET | `/applicants/all` | Получить всех абитуриентов | - |

#### AdminResource (`/api/admin`)
| Метод | Путь | Описание | Параметры |
|-------|------|----------|-----------|
| POST | `/admin/finalize/{facultyId}` | Утвердить ведомость зачисления | Path: facultyId |

### 3.3 Сервисы и методы

#### AdmissionService
| Метод | Возвращаемый тип | Описание |
|-------|------------------|----------|
| `createFaculty(String name, int planSize, int passingScore)` | Faculty | Создание нового факультета |
| `getAllFaculties()` | List<Faculty> | Получение списка всех факультетов |
| `registerApplicant(String fullName, int certificateScore, long facultyId)` | Applicant | Регистрация абитуриента на факультет |
| `addExamScore(long applicantId, String subject, int score)` | void | Добавление оценки по предмету с пересчетом totalScore |
| `getAllApplicants()` | List<Applicant> | Получение всех абитуриентов (сортировка по totalScore DESC) |
| `finalizeAdmission(long facultyId)` | String | **Ключевой метод:** зачисление абитуриентов на основе проходного балла и плана набора |

#### EntityManagerHelper
| Метод | Возвращаемый тип | Описание |
|-------|------------------|----------|
| `getEntityManager()` | EntityManager | Получение EntityManager из фабрики |
| `close()` | void | Закрытие фабрики EntityManagerFactory |

### 3.4 Repository-интерфейсы
В данном проекте **не используются** Spring Data Repository интерфейсы. Вместо этого применяется прямой доступ через `EntityManager` (JPA) в сервисном слое.

---

## 4. ШАБЛОНЫ ПРОЕКТИРОВАНИЯ GoF

### 4.1 Singleton (Одиночка)
**Реализация:** `EntityManagerHelper`
```java
public class EntityManagerHelper {
    private static final EntityManagerFactory emf;
    
    static {
        emf = Persistence.createEntityManagerFactory("admissionPU");
    }
    
    public static EntityManager getEntityManager() {
        return emf.createEntityManager();
    }
}
```
**Описание:** Гарантирует существование только одного экземпляра `EntityManagerFactory` на всё приложение. Инициализация происходит один раз при загрузке класса (static блок).

### 4.2 Service Layer (Сервисный слой)
**Реализация:** `AdmissionService`
**Описание:** Инкапсулирует всю бизнес-логику приложения (регистрация, подсчет баллов, зачисление). Отделяет бизнес-правила от REST-контроллеров и уровня доступа к данным.

### 4.3 DTO (Data Transfer Object)
**Реализация:** Внутренние классы в `ApplicantResource`:
- `ApplicantDTO` (fullName, certificateScore, facultyId)
- `ScoreDTO` (subject, score)

**Описание:** Используется для передачи данных между клиентом и сервером, скрывая внутреннюю структуру entity-классов.

### 4.4 Strategy (Стратегия) - неявно
**Реализация:** Алгоритм сортировки и отбора в `finalizeAdmission()`:
```java
passed.sort((a1, a2) -> a2.getTotalScore().compareTo(a1.getTotalScore()));
List<Applicant> admittedList = passed.stream().limit(plan).collect(Collectors.toList());
```
**Описание:** Алгоритм зачисления инкапсулирован в одном методе и может быть заменен без изменения других частей системы.

---

## 5. ТЕХНОЛОГИЧЕСКИЙ СТЕК

| Компонент | Технология | Версия |
|-----------|------------|--------|
| **Язык программирования** | Java | 17 |
| **Фреймворк** | Jakarta EE | 10.0.0 |
| **REST API** | Jersey (JAX-RS implementation) | 3.1.3 |
| **JPA/Hibernate** | Hibernate ORM | 6.4.0.Final |
| **СУБД** | H2 Database | 2.2.224 |
| **Система сборки** | Maven | - |
| **Упаковка** | WAR (Web Application Archive) | - |
| **JSON обработка** | Jackson (через jersey-media-json-jackson) | 3.1.3 |
| **DI Container** | HK2 (через jersey-hk2) | 3.1.3 |
| **UI** | Vanilla HTML5 + CSS3 + JavaScript (ES6+) | - |
| **Пул соединений** | H2 встроенный (для in-memory БД) | - |
| **Servlet контейнер** | Любой Jakarta EE 10 совместимый (Tomcat 10+, WildFly, Payara) | - |

---

## 6. БИЗНЕС-ЛОГИКА

### 6.1 Основные алгоритмы

#### Алгоритм регистрации абитуриента на факультет
1. Проверка существования факультета по ID
2. Создание объекта `Applicant` с данными (ФИО, балл аттестата)
3. Установка связи с `Faculty`
4. Сохранение в БД с начальным статусом `PENDING`
5. Присвоение начального `totalScore = certificateScore`

#### Алгоритм ввода баллов по предметам
1. Поиск абитуриента по ID
2. Создание объекта `ExamScore` (предмет, балл)
3. Добавление в коллекцию `examScores` абитуриента
4. **Пересчет общей суммы:**
   ```java
   int cert = a.getCertificateScore() != null ? a.getCertificateScore() : 0;
   int examSum = a.getExamScores().stream().mapToInt(ExamScore::getScore).sum();
   a.setTotalScore(cert + examSum);
   ```
5. Обновление записи в БД через `em.merge(a)`

#### Алгоритм зачисления (finalizeAdmission)
1. Получение факультета по ID
2. Загрузка всех абитуриентов факультета со статусом `PENDING`
3. **Пересчет баллов на сервере** (защита от рассинхрона):
   - Суммирование балла аттестата и всех экзаменов
   - Обновление `totalScore` в сущности
4. Фильтрация по проходному баллу: `totalScore >= passingScore`
5. Сортировка по убыванию баллов
6. Отбор top-N по плану набора: `.limit(planSize)`
7. Обновление статусов:
   - `ADMITTED` — вошедшие в план
   - `NOT_ADMITTED` — остальные
8. Фиксация транзакции

#### Работа с транзакциями
Все операции записи используют паттерн:
```java
em.getTransaction().begin();
// ... операции ...
em.getTransaction().commit();
// При ошибке: rollback
```

### 6.2 Валидация
- **На уровне UI (JavaScript):** Проверка заполненности полей, диапазоны значений (0-100 для баллов, plan > 0)
- **На уровне REST:** Проверка в `FacultyResource.create()`:
  - name не пустой
  - plan >= 1
  - passingScore >= 0
- **На уровне БД:** NOT NULL ограничения, UNIQUE на name факультета

---

## 7. ПРИМЕРЫ КОДА

### 7.1 Entity класс Applicant
```java
@Entity
@Table(name = "applicants")
public class Applicant implements Serializable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    @Column(name = "certificate_score")
    private Integer certificateScore;

    @Column(name = "total_score")
    private Integer totalScore;

    @Enumerated(EnumType.STRING)
    private AdmissionStatus status = AdmissionStatus.PENDING;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "faculty_id", nullable = false)
    private Faculty faculty;

    @OneToMany(mappedBy = "applicant", cascade = CascadeType.ALL, 
               orphanRemoval = true, fetch = FetchType.EAGER)
    private List<ExamScore> examScores = new ArrayList<>();

    public enum AdmissionStatus { PENDING, ADMITTED, NOT_ADMITTED }
    
    // Геттеры и сеттеры...
}
```

### 7.2 Entity класс Faculty
```java
@Entity
@Table(name = "faculties")
public class Faculty implements Serializable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String name;

    @Column(name = "plan_size", nullable = false)
    private Integer planSize;

    @Column(name = "passing_score", nullable = false)
    private Integer passingScore;
    
    // Конструктор и геттеры/сеттеры...
}
```

### 7.3 Контроллер ApplicantResource
```java
@Path("/applicants")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ApplicantResource {
    private final AdmissionService service = new AdmissionService();

    @POST
    public Response register(ApplicantDTO dto) {
        try {
            Applicant a = service.registerApplicant(
                dto.fullName, dto.certificateScore, dto.facultyId);
            return Response.status(201).entity(a).build();
        } catch (Exception e) {
            return Response.status(400)
                    .entity("{\"error\":\"" + e.getMessage() + "\"}")
                    .build();
        }
    }

    @POST
    @Path("/{id}/scores")
    public Response addScore(@PathParam("id") long id, ScoreDTO dto) {
        try {
            service.addExamScore(id, dto.subject, dto.score);
            return Response.ok().build();
        } catch (Exception e) {
            return Response.status(400)
                    .entity("{\"error\":\"" + e.getMessage() + "\"}")
                    .build();
        }
    }

    @GET
    @Path("/all")
    public List<Applicant> getAll() {
        return service.getAllApplicants();
    }

    // DTO классы...
}
```

### 7.4 Сервис AdmissionService (ключевой метод)
```java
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

        // 2. Пересчитываем баллы на сервере
        for (Applicant a : candidates) {
            int cert = a.getCertificateScore() != null ? a.getCertificateScore() : 0;
            int examSum = a.getExamScores().stream().mapToInt(ExamScore::getScore).sum();
            int total = cert + examSum;
            a.setTotalScore(total);

            if (total >= passingScore) {
                passed.add(a);
            }
        }

        // 3. Сортируем и ограничиваем планом
        passed.sort((a1, a2) -> a2.getTotalScore().compareTo(a1.getTotalScore()));
        List<Applicant> admittedList = passed.stream().limit(plan).collect(Collectors.toList());
        Set<Long> admittedIds = admittedList.stream().map(Applicant::getId).collect(Collectors.toSet());

        // 4. Обновляем статусы
        for (Applicant a : candidates) {
            if (admittedIds.contains(a.getId())) {
                a.setStatus(Applicant.AdmissionStatus.ADMITTED);
            } else {
                a.setStatus(Applicant.AdmissionStatus.NOT_ADMITTED);
            }
            em.merge(a);
        }

        em.getTransaction().commit();
        return "Зачислено: " + admittedList.size() + " из " + plan + " мест.";

    } catch (Exception e) {
        if (em != null && em.getTransaction().isActive()) 
            em.getTransaction().rollback();
        throw e;
    } finally {
        if (em != null && em.isOpen()) em.close();
    }
}
```

### 7.5 Конфигурация подключения к БД (persistence.xml)
```xml
<?xml version="1.0" encoding="UTF-8"?>
<persistence xmlns="https://jakarta.ee/xml/ns/persistence"
             version="3.0">
    <persistence-unit name="admissionPU" transaction-type="RESOURCE_LOCAL">
        <provider>org.hibernate.jpa.HibernatePersistenceProvider</provider>
        
        <class>entity.Faculty</class>
        <class>entity.Applicant</class>
        <class>entity.ExamScore</class>

        <properties>
            <property name="jakarta.persistence.jdbc.driver" value="org.h2.Driver"/>
            <property name="jakarta.persistence.jdbc.url" 
                      value="jdbc:h2:mem:admission;DB_CLOSE_DELAY=-1"/>
            <property name="jakarta.persistence.jdbc.user" value="sa"/>
            <property name="jakarta.persistence.jdbc.password" value=""/>

            <property name="hibernate.dialect" value="org.hibernate.dialect.H2Dialect"/>
            <property name="hibernate.hbm2ddl.auto" value="update"/>
            <property name="hibernate.show_sql" value="true"/>
            <property name="hibernate.format_sql" value="true"/>
        </properties>
    </persistence-unit>
</persistence>
```

---

## 8. ДИАГРАММЫ

### 8.1 Диаграмма классов (UML)

```
┌─────────────────────────┐       ┌─────────────────────────┐
│      Faculty            │       │       Applicant         │
├─────────────────────────┤       ├─────────────────────────┤
│ - id: Long              │◄──────│ - id: Long              │
│ - name: String          │  1  N │ - fullName: String      │
│ - planSize: Integer     │       │ - certificateScore: Int │
│ - passingScore: Integer │       │ - totalScore: Integer   │
├─────────────────────────┤       │ - status: Enum          │
│ + getId()               │       │ - faculty: Faculty      │
│ + getName()             │       │ - examScores: List      │
│ + getPlanSize()         │       ├─────────────────────────┤
│ + getPassingScore()     │       │ + getId()               │
└─────────────────────────┘       │ + getTotalScore()       │
                                  │ + getStatus()           │
                                  └───────────┬─────────────┘
                                              │ 1
                                              │
                                              │ N
                                  ┌───────────▼─────────────┐
                                  │      ExamScore          │
                                  ├─────────────────────────┤
                                  │ - id: Long              │
                                  │ - subject: String       │
                                  │ - score: Integer        │
                                  │ - applicant: Applicant  │
                                  ├─────────────────────────┤
                                  │ + getId()               │
                                  │ + getSubject()          │
                                  │ + getScore()            │
                                  └─────────────────────────┘
```

### 8.2 ER-диаграмма базы данных

```
┌──────────────────────────┐
│       faculties          │
├──────────────────────────┤
│ PK id        BIGINT      │
│    name      VARCHAR     │
│    plan_size INT         │
│    passing   INT         │
└────────────┬─────────────┘
             │
             │ FK faculty_id
             │
             ▼
┌──────────────────────────┐
│       applicants         │
├──────────────────────────┤
│ PK id        BIGINT      │
│    full_name VARCHAR     │
│    cert_score INT        │
│    total_score INT       │
│    status    VARCHAR     │
│ FK faculty_id BIGINT     │
└────────────┬─────────────┘
             │
             │ FK applicant_id
             │
             ▼
┌──────────────────────────┐
│       exam_scores        │
├──────────────────────────┤
│ PK id        BIGINT      │
│    subject   VARCHAR     │
│    score     INT         │
│ FK applicant_id BIGINT   │
└──────────────────────────┘
```

---

## ЗАКЛЮЧЕНИЕ

Проект представляет собой полнофункциональную систему приемной комиссии с:

- ✅ Регистрацией абитуриентов на факультеты с фиксированным планом набора
- ✅ Вводом и хранением баллов по предметам ЕГЭ и аттестату
- ✅ Автоматическим подсчетом суммы баллов
- ✅ Алгоритмом зачисления на основе проходного балла и конкурса мест
- ✅ Утверждением результатов администратором через ведомость
- ✅ REST API для интеграции
- ✅ Веб-интерфейсом на чистом JavaScript

**Архитектурные особенности:**
- Использование Jakarta EE 10 вместо Spring Boot
- Ручное управление транзакциями через EntityManager
- In-memory база данных H2 для демонстрации/тестирования
- Отсутствие Spring Data Repository — прямой JPA доступ
