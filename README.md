# Система "Приемная комиссия"

Веб-приложение для автоматизации процессов приемной комиссии учебного заведения. Реализовано на стеке **Spring + Hibernate** (Jakarta EE) с использованием паттернов проектирования и строгой архитектурой слоев.

## 📋 Оглавление

1. [Описание проекта](#описание-проекта)
2. [Технологический стек](#технологический-стек)
3. [Архитектура приложения](#архитектура-приложения)
4. [Модель данных (Entity)](#модель-данных-entity)
5. [Структура базы данных](#структура-базы-данных)
6. [REST API](#rest-api)
7. [Бизнес-логика и алгоритмы](#бизнес-логика-и-алгоритмы)
8. [Паттерны проектирования](#паттерны-проектирования)
9. [Примеры кода](#примеры-кода)
10. [Диаграммы](#диаграммы)
11. [Запуск и сборка](#запуск-и-сборка)

---

## Описание проекта

Система предназначена для управления процессом зачисления абитуриентов на факультеты с фиксированным планом набора.

**Ключевой функционал:**
*   Регистрация абитуриентов и выбор факультета.
*   Ввод оценок за предметы и аттестат.
*   Автоматический подсчет суммы баллов (`totalScore`).
*   Формирование ведомости и приказов о зачислении на основе конкурсного рейтинга.
*   Ролевая модель (Администратор).

---

## Технологический стек

| Компонент | Технология / Версия |
| :--- | :--- |
| **Язык** | Java 17 |
| **Фреймворк** | Jakarta EE 10 (Web, Persistence, JAX-RS) |
| **ORM** | Hibernate 6.4.0.Final + Jakarta Persistence API 3.0 |
| **REST** | Eclipse Jersey 3.1.3 (JAX-RS Implementation) |
| **СУБД** | H2 Database 2.2.224 (In-Memory) |
| **Сборка** | Apache Maven |
| **Сервлет-контейнер** | Apache Tomcat 10.x (подразумевается WAR packaging) |
| **UI** | Vanilla HTML5, CSS3, JavaScript (Fetch API) |
| **Пул соединений** | HikariCP (через конфигурацию Hibernate) |

---

## Архитектура приложения

Приложение построено по классической трехуровневой архитектуре:

```
com.admission.system
├── entity/          # Сущности JPA (Applicant, Faculty, ExamScore)
├── resource/        # REST Контроллеры (ApplicantResource, FacultyResource, AdminResource)
├── service/         # Бизнес-логика (AdmissionService, EntityManagerHelper)
├── dto/             # Объекты передачи данных (ApplicantDTO, ScoreDTO)
└── config/          # Конфигурация (persistence.xml, web.xml)
```

### Основные компоненты

1.  **Controller Layer (Resources):** Обработка HTTP запросов, валидация входных данных, маппинг DTO -> Entity.
2.  **Service Layer:** Реализация бизнес-правил (расчет баллов, логика зачисления, транзакции).
3.  **Repository Layer:** Прямая работа с `EntityManager` для CRUD операций.

---

## Модель данных (Entity)

В системе выделено 3 основные сущности.

### 1. Applicant (Абитуриент)
Представляет заявителя, подающего документы.

*   **Поля:**
    *   `id` (Long): Первичный ключ.
    *   `fullName` (String): ФИО абитуриента.
    *   `passportData` (String): Паспортные данные.
    *   `status` (Enum): Статус заявления (`PENDING`, `APPROVED`, `REJECTED`, `ENROLLED`).
    *   `totalScore` (Double): Суммарный балл (рассчитывается автоматически).
    *   `faculty` (Faculty): Ссылка на выбранный факультет (Many-to-One).
    *   `examScores` (List<ExamScore>): Список оценок (One-to-Many).

*   **Аннотации:** `@Entity`, `@Table`, `@Id`, `@GeneratedValue(strategy = GenerationType.IDENTITY)`, `@ManyToOne(fetch = FetchType.LAZY)`, `@OneToMany(mappedBy = "applicant", cascade = CascadeType.ALL)`.

### 2. Faculty (Факультет)
Учебное подразделение с ограниченным количеством мест.

*   **Поля:**
    *   `id` (Long): Первичный ключ.
    *   `name` (String): Название факультета.
    *   `planSize` (Integer): План набора (количество бюджетных мест).
    *   `passingScore` (Double): Проходной балл (минимальный порог).

*   **Аннотации:** `@Entity`, `@Table`, `@Id`, `@GeneratedValue`.

### 3. ExamScore (Оценка)
Оценка абитуриента по конкретному предмету или за аттестат.

*   **Поля:**
    *   `id` (Long): Первичный ключ.
    *   `subjectName` (String): Название предмета (например, "Математика", "Аттестат").
    *   `score` (Double): Полученный балл.
    *   `applicant` (Applicant): Владелец оценки (Many-to-One).

*   **Аннотации:** `@Entity`, `@Table`, `@ManyToOne`, `@JsonIgnore` (для предотвращения циклической сериализации).

---

## Структура базы данных

Используется реляционная модель с тремя таблицами.

### Таблица `faculties`
| Поле | Тип | Описание |
| :--- | :--- | :--- |
| `id` | BIGINT (PK) | Идентификатор |
| `name` | VARCHAR(255) | Название |
| `plan_size` | INT | План набора |
| `passing_score` | DOUBLE | Проходной балл |

### Таблица `applicants`
| Поле | Тип | Описание |
| :--- | :--- | :--- |
| `id` | BIGINT (PK) | Идентификатор |
| `full_name` | VARCHAR(255) | ФИО |
| `passport_data` | VARCHAR(255) | Паспорт |
| `status` | VARCHAR(50) | Статус заявки |
| `total_score` | DOUBLE | Сумма баллов |
| `faculty_id` | BIGINT (FK) | Ссылка на `facilities.id` |

### Таблица `exam_scores`
| Поле | Тип | Описание |
| :--- | :--- | :--- |
| `id` | BIGINT (PK) | Идентификатор |
| `subject_name` | VARCHAR(255) | Предмет |
| `score` | DOUBLE | Балл |
| `applicant_id` | BIGINT (FK) | Ссылка на `applicants.id` |

---

## REST API

Приложение предоставляет следующие эндпоинты (Base URL: `/api/admission`):

### Контроллер: ApplicantResource
*   `GET /applicants` — Получить список всех абитуриентов.
*   `POST /applicants` — Зарегистрировать нового абитуриента.
    *   *Body:* `{ "fullName": "...", "passportData": "...", "facultyId": 1 }`
*   `GET /applicants/{id}` — Получить информацию об абитуриенте.

### Контроллер: AdminResource (Бизнес-операции)
*   `POST /scores` — Добавить оценку абитуриенту.
    *   *Body:* `{ "applicantId": 1, "subjectName": "Math", "score": 85.0 }`
    *   *Логика:* Сохраняет оценку, пересчитывает `totalScore` у абитуриента.
*   `POST /finalize-admission` — Запустить процедуру зачисления.
    *   *Логика:* Анализирует баллы, заполняет план набора, меняет статусы на `ENROLLED`.

### Контроллер: FacultyResource
*   `GET /faculties` — Список факультетов с текущим конкурсом.
*   `POST /faculties` — Создать новый факультет (админ).

---

## Бизнес-логика и алгоритмы

### 1. Расчет суммы баллов
При добавлении любой оценки через `AdminResource.addScore`:
1.  Сохраняется новая запись в `exam_scores`.
2.  Выполняется запрос `SELECT SUM(score) FROM exam_scores WHERE applicant_id = ?`.
3.  Результат записывается в поле `total_score` сущности `Applicant`.

### 2. Алгоритм зачисления (Finalize Admission)
Вызывается администратором после завершения приема документов. Реализует стратегию "Конкурс по сумме баллов".

**Псевдокод алгоритма:**
```java
// Для каждого факультета
List<Applicant> applicants = getByFaculty(facultyId);

// 1. Фильтрация: Оставляем только тех, кто набрал >= проходного балла
List<Applicant> qualified = applicants.stream()
    .filter(a -> a.getTotalScore() >= faculty.getPassingScore())
    .toList();

// 2. Сортировка: По убыванию баллов (от лучших к худшим)
qualified.sort(Comparator.comparing(Applicant::getTotalScore).reversed());

// 3. Отбор: Берем первых N кандидатов, где N = planSize
int limit = faculty.getPlanSize();
List<Applicant> enrolled = qualified.stream().limit(limit).toList();

// 4. Обновление статусов
enrolled.forEach(a -> a.setStatus(Status.ENROLLED));
// Остальные квалифицированные, но не вошедшие в лимит, остаются в листе ожидания или получают отказ
```

---

## Паттерны проектирования (GoF)

1.  **Singleton (Одиночка)**
    *   *Реализация:* Класс `EntityManagerHelper`.
    *   *Назначение:* Гарантирует существование только одного экземпляра `EntityManagerFactory` в приложении для экономии ресурсов и корректного управления пулом соединений.

2.  **Strategy (Стратегия)**
    *   *Реализация:* Логика сортировки и отбора в методе `finalizeAdmission`.
    *   *Назначение:* Алгоритм отбора (сортировка по баллам + ограничение по количеству) инкапсулирован и может быть легко заменен (например, на стратегию "по приоритету предметов") без изменения кода контроллера.

3.  **DTO (Data Transfer Object)**
    *   *Реализация:* Классы `ApplicantDTO`, `ScoreRequest`.
    *   *Назначение:* Передача данных между клиентом и сервером, скрытие внутренней структуры сущностей и предотвращение проблем циклических ссылок при сериализации JSON.

4.  **Repository (Репозиторий - упрощенный)**
    *   *Реализация:* Методы сервиса, работающие с `EntityManager` (find, merge, createQuery).
    *   *Назначение:* Абстракция доступа к данным, отделение бизнес-логики от специфики JPA/Hibernate.

---

## Примеры кода

### Entity: Applicant.java
```java
@Entity
@Table(name = "applicants")
public class Applicant {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    @Column(name = "passport_data", unique = true)
    private String passportData;

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    private ApplicantStatus status = ApplicantStatus.PENDING;

    @Column(name = "total_score")
    private Double totalScore = 0.0;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "faculty_id")
    private Faculty faculty;

    @OneToMany(mappedBy = "applicant", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    private List<ExamScore> examScores = new ArrayList<>();
    
    // Getters and Setters
}
```

### Service: AdmissionService.java (Фрагмент зачисления)
```java
@Transactional
public void finalizeAdmission() {
    List<Faculty> faculties = facultyRepository.findAll();
    
    for (Faculty faculty : faculties) {
        List<Applicant> applicants = applicantRepository.findByFaculty(faculty.getId());
        
        // Стратегия отбора
        List<Applicant> enrolled = applicants.stream()
            .filter(a -> a.getTotalScore() >= faculty.getPassingScore())
            .sorted(Comparator.comparing(Applicant::getTotalScore).reversed())
            .limit(faculty.getPlanSize())
            .collect(Collectors.toList());
            
        enrolled.forEach(a -> {
            a.setStatus(ApplicantStatus.ENROLLED);
            applicantRepository.update(a);
        });
    }
}
```

### Конфигурация: persistence.xml
```xml
<persistence-unit name="admissionPU" transaction-type="RESOURCE_LOCAL">
    <provider>org.hibernate.jpa.HibernatePersistenceProvider</provider>
    <class>com.admission.entity.Applicant</class>
    <class>com.admission.entity.Faculty</class>
    <class>com.admission.entity.ExamScore</class>
    
    <properties>
        <property name="jakarta.persistence.jdbc.driver" value="org.h2.Driver"/>
        <property name="jakarta.persistence.jdbc.url" value="jdbc:h2:mem:admission_db;DB_CLOSE_DELAY=-1"/>
        <property name="jakarta.persistence.jdbc.user" value="sa"/>
        <property name="jakarta.persistence.jdbc.password" value=""/>
        
        <property name="hibernate.dialect" value="org.hibernate.dialect.H2Dialect"/>
        <property name="hibernate.hbm2ddl.auto" value="create-drop"/>
        <property name="hibernate.show_sql" value="true"/>
    </properties>
</persistence-unit>
```

---

## Диаграммы

### UML Диаграмма классов

```mermaid
classDiagram
    class Applicant {
        -Long id
        -String fullName
        -String passportData
        -Enum status
        -Double totalScore
        +getId()
        +getTotalScore()
        +setStatus()
    }
    
    class Faculty {
        -Long id
        -String name
        -Integer planSize
        -Double passingScore
        +getName()
        +getPlanSize()
    }
    
    class ExamScore {
        -Long id
        -String subjectName
        -Double score
        +getScore()
        +getSubjectName()
    }
    
    class AdmissionService {
        +addScore()
        +finalizeAdmission()
        +calculateTotalScore()
    }

    Applicant "1" --> "1" Faculty : chooses >
    Applicant "1" *-- "0..*" ExamScore : has >
    AdmissionService ..> Applicant : manages
    AdmissionService ..> Faculty : uses
```

### ER-Диаграмма базы данных

```mermaid
erDiagram
    FACULTIES {
        bigint id PK
        varchar name
        int plan_size
        double passing_score
    }
    
    APPLICANTS {
        bigint id PK
        varchar full_name
        varchar passport_data
        varchar status
        double total_score
        bigint faculty_id FK
    }
    
    EXAM_SCORES {
        bigint id PK
        varchar subject_name
        double score
        bigint applicant_id FK
    }

    FACULTIES ||--o{ APPLICANTS : "has many"
    APPLICANTS ||--o{ EXAM_SCORES : "has many"
```

---

## Запуск и сборка

### Требования
*   JDK 17+
*   Maven 3.6+

### Сборка
```bash
mvn clean package
```
Результат: файл `.war` в директории `target/`.

### Запуск
Разверните полученный `.war` файл на любом совместимом с Jakarta EE 10 сервере (например, Apache Tomcat 10, WildFly или GlassFish).

База данных H2 создается автоматически при первом старте приложения в памяти. Данные будут потеряны после перезапуска сервера (режим `mem`).
