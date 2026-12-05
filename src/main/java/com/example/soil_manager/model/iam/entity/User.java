package com.example.soil_manager.model.iam.entity;

import jakarta.persistence.*; // Thư viện chứa các annotation và interface @Entity @Table @Id @Column ...
import lombok.*; // giúp giảm lượng code Java phải viết thủ công, đặc biệt là các phương thức Getter, Setter, Constructor...
import com.example.soil_manager.model.iam.enums.UserTypes;
import org.hibernate.annotations.ColumnDefault;


@Entity // Đánh dấu 1 class là entity
@Table(name="users", schema = "iam") // Chỉ định tên bảng
@Getter @Setter
@NoArgsConstructor //
@AllArgsConstructor
@Builder

public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // Yêu cầu database tự động sinh giá trị ID khi thêm người dùng mới.
    private Long id; // Id

    @Column(nullable = false, unique = true, length = 100)
    private String username;

    @Column(nullable = false, unique = true, length = 320)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "full_name")
    private String fullName;

    @Column(nullable = false)
    @Builder.Default
    private Boolean enable = true;

    @Enumerated(EnumType.STRING)
    @Column(name = "plan", nullable = false, length = 30)
    @ColumnDefault("'FREE'")
    @Builder.Default
    private UserTypes plan = UserTypes.FREE;
}
