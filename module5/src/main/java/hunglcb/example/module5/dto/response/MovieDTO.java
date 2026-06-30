package hunglcb.example.module5.dto.response;

import hunglcb.example.module5.enums.MovieStatus;
import lombok.*;
import org.jspecify.annotations.Nullable;

import java.time.LocalDate;

@Getter
@Setter
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MovieDTO {

    private Integer id;
    private String title;
    private String description;
    private String director;
    private String actor;
    private String brand;
    private Integer durationMinutes;
    private LocalDate releaseDate;
    private String posterUrl;
    private String trailerUrl;
    private String language;
    private MovieStatus status;

    /**
     * Hỗ trợ kiểm tra "rỗng" tương tự Optional.isEmpty()
     * (được dùng trong một số controller admin cũ).
     */
    public boolean isEmpty() {
        return this.id == null;
    }

    /**
     * Hỗ trợ lấy chính DTO, tương tự Optional.get()
     * (chỉ để tránh lỗi biên dịch ở những chỗ dùng kiểu Optional cũ).
     */
    public @Nullable Object get() {
        return this;
    }
}


