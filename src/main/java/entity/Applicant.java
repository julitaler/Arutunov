package entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties; // Импортируйте это если есть, или удалите строку ниже если нет джексон аннотаций
import jakarta.persistence.*;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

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

    // ИЗМЕНЕНО НА EAGER, чтобы данные грузились сразу
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "faculty_id", nullable = false)
    private Faculty faculty;

    // ИЗМЕНЕНО НА EAGER, чтобы предметы грузились сразу
    @OneToMany(mappedBy = "applicant", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<ExamScore> examScores = new ArrayList<>();

    public enum AdmissionStatus { PENDING, ADMITTED, NOT_ADMITTED }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public Integer getCertificateScore() { return certificateScore; }
    public void setCertificateScore(Integer certificateScore) { this.certificateScore = certificateScore; }
    public Integer getTotalScore() { return totalScore; }
    public void setTotalScore(Integer totalScore) { this.totalScore = totalScore; }
    public AdmissionStatus getStatus() { return status; }
    public void setStatus(AdmissionStatus status) { this.status = status; }
    public Faculty getFaculty() { return faculty; }
    public void setFaculty(Faculty faculty) { this.faculty = faculty; }
    public List<ExamScore> getExamScores() { return examScores; }
}