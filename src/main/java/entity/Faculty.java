package entity;

import jakarta.persistence.*;
import java.io.Serializable;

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

    public Faculty() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Integer getPlanSize() { return planSize; }
    public void setPlanSize(Integer planSize) { this.planSize = planSize; }
    public Integer getPassingScore() { return passingScore; }
    public void setPassingScore(Integer passingScore) { this.passingScore = passingScore; }
}