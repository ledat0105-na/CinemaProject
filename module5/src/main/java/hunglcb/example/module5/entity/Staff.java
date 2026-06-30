package hunglcb.example.module5.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(name = "staffs", schema = "cinema_db")
public class Staff {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "staff_code", unique = true, nullable = true, length = 10)
    private String staffCode;

    @Column(unique = true, nullable = false, length = 50)
    private String username;

    @Column(length = 255, nullable = false)
    private String password;

    @Column(name = "full_name", length = 100, nullable = false)
    private String fullName;

    @Column(length = 100, nullable = false, unique = true)
    private String email;

    @Column(length = 15)
    private String phone;

    @Column(name = "id_card", unique = true, nullable = false, length = 12)
    private String idCard;

    @Column(length = 100)
    private String address;

    @Column(name = "birth_date", nullable = true)
    private LocalDate birthDate;

    @Column(nullable = false, length = 10)
    private String gender;

    @Column(name = "avatar_url")
    private String avatarUrl;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "role_id", nullable = false)
    private Role role;

    @Column(name = "is_active", columnDefinition = "BOOLEAN DEFAULT TRUE")
    @Builder.Default
    private Boolean active = true;

    //    @Column(name = "created_at")
//    private LocalDateTime createdAt;
    @Builder.Default
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @OneToMany(mappedBy = "staff")
    private List<Booking> bookings;

    @Transient
    public LocalDate getDob() {
        return this.birthDate;
    }

    public void setDob(LocalDate dob) {
        this.birthDate = dob;
    }

}
