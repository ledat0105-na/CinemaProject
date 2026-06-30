package hunglcb.example.module5.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@Service
public class AvatarService {

    private final Cloudinary cloudinary;

    public AvatarService(Cloudinary cloudinary) {
        this.cloudinary = cloudinary;
    }

    public String store(MultipartFile file, String ownerType, Integer ownerId) throws IOException {
        Map result = cloudinary.uploader().upload(
                file.getBytes(),
                ObjectUtils.asMap(
                        "public_id", "avatars/" + ownerType + "-" + ownerId + "-" + System.currentTimeMillis(),
                        "overwrite", true
                )
        );
        return (String) result.get("secure_url");
    }
}

