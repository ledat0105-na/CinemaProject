package hunglcb.example.module5.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class FileUploadService {

    private final Cloudinary cloudinary;

    public String uploadAvatar(MultipartFile file, String username) throws IOException {
        if (file == null || file.isEmpty()) return null;

        // Tạo tên file duy nhất trên Cloudinary
        String fileName = username + "_" + UUID.randomUUID().toString().substring(0, 8);

        // Upload lên Cloudinary
        Map uploadResult = cloudinary.uploader().upload(file.getBytes(), ObjectUtils.asMap(
                "public_id", fileName,     // tên file
                "folder", "avatars",       // thư mục trên cloud
                "resource_type", "image",  // loại file
                "overwrite", true          // ghi đè nếu trùng
        ));

        // Lấy URL public từ result
        String avatarUrl = (String) uploadResult.get("secure_url");

        log.info("Upload thành công: {}", avatarUrl);
        return avatarUrl;
    }

    public void deleteOldAvatar(String oldUrl) {
        if (oldUrl == null || oldUrl.isBlank() || oldUrl.contains("default")) return;

        try {
            // Lấy public_id từ URL (ví dụ: avatars/user123_abc123)
            String publicId = oldUrl.split("/avatars/")[1].split("\\.")[0];
            cloudinary.uploader().destroy("avatars/" + publicId, ObjectUtils.emptyMap());
            log.info("Xóa ảnh cũ thành công: {}", oldUrl);
        } catch (Exception e) {
            log.warn("Xóa ảnh cũ thất bại: {}", e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    public String uploadPoster(MultipartFile file, String movieTitle) {
        if (file == null || file.isEmpty()) {
            return null;
        }

        try {
            // Tạo public_id từ tên phim và timestamp để tránh trùng
            String publicId = "movie-posters/" +
                    (movieTitle != null ? movieTitle.replaceAll("[^a-zA-Z0-9]", "-").toLowerCase() : "movie") +
                    "-" + System.currentTimeMillis();

            // Upload lên Cloudinary
            Map<String, Object> result = cloudinary.uploader().upload(
                    file.getBytes(),
                    ObjectUtils.asMap(
                            "public_id", publicId,
                            "folder", "movie-posters",
                            "overwrite", true,
                            "resource_type", "image"
                    )
            );

            // Trả về secure_url từ Cloudinary
            return (String) result.get("secure_url");

        } catch (IOException e) {
            throw new RuntimeException("Không thể upload ảnh poster lên Cloudinary: " + e.getMessage(), e);
        }
    }

    @SuppressWarnings("unchecked")
    public String uploadPromotionImage(MultipartFile file, String promotionName) {
        if (file == null || file.isEmpty()) {
            return null;
        }

        try {
            String sanitizedName = promotionName != null
                    ? promotionName.replaceAll("[^a-zA-Z0-9]", "_")
                    : "promotion";

            String publicId = "promotions/" + sanitizedName + "_" + UUID.randomUUID().toString().substring(0, 8);

            Map<String, Object> result = cloudinary.uploader().upload(file.getBytes(),
                    ObjectUtils.asMap(
                            "public_id", publicId,
                            "overwrite", true,
                            "resource_type", "image"));

            return (String) result.get("secure_url");

        } catch (IOException e) {
            throw new RuntimeException("Không thể upload ảnh khuyến mãi lên Cloudinary: " + e.getMessage(), e);
        }
    }

    public void deleteOldPromotionImage(String oldImageUrl) {
        if (oldImageUrl == null || oldImageUrl.isEmpty() || !oldImageUrl.contains("cloudinary")) {
            return;
        }

        try {
            int startIndex = oldImageUrl.indexOf("promotions/");
            if (startIndex != -1) {
                String publicId = oldImageUrl.substring(startIndex, oldImageUrl.lastIndexOf("."));
                cloudinary.uploader().destroy(publicId, ObjectUtils.emptyMap());
            }
        } catch (Exception e) {
            System.err.println("Không thể xóa ảnh khuyến mãi cũ trên Cloudinary: " + e.getMessage());
        }
    }
}