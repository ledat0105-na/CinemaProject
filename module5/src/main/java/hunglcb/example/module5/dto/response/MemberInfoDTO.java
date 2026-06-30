package hunglcb.example.module5.dto.response;

import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
class MemberInfoDTO {
    private Integer userId;
    private String membershipCode;
    private String fullName;
    private String phone;
    private Integer loyaltyPoints;
}
