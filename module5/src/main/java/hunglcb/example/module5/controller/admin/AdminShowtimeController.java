package hunglcb.example.module5.controller.admin;

import hunglcb.example.module5.entity.Showtime;
import hunglcb.example.module5.repository.ShowtimeRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Optional;

@Controller
@RequestMapping("/admin/showtimes")
public class AdminShowtimeController {

    @Autowired
    private ShowtimeRepository showtimeRepository;

    @PersistenceContext
    private EntityManager entityManager;

    /**
     * Xóa showtime (hard delete - xóa thật trong database)
     */
    @PostMapping("/{id}/delete")
    @Transactional
    public String deleteShowtime(@PathVariable("id") Integer id,
                                 @RequestParam(value = "movieId", required = false) Integer movieId,
                                 RedirectAttributes redirectAttributes) {
        Integer redirectMovieId = null;
        try {
            System.out.println("=== DELETING SHOWTIME ===");
            System.out.println("Showtime ID: " + id);
            System.out.println("MovieId from request: " + movieId);

            Optional<Showtime> showtimeOpt = showtimeRepository.findById(id);
            if (showtimeOpt.isPresent()) {
                Showtime showtime = showtimeOpt.get();

                // Lấy movieId từ showtime nếu không có trong request
                if (movieId == null && showtime.getMovieAvailableFormat() != null
                        && showtime.getMovieAvailableFormat().getId() != null) {
                    redirectMovieId = showtime.getMovieAvailableFormat().getId().getMovieId();
                    System.out.println("MovieId from showtime: " + redirectMovieId);
                } else {
                    redirectMovieId = movieId;
                }

                // Kiểm tra xem showtime có tickets không bằng native query
                Long ticketCount = (Long) entityManager.createNativeQuery(
                        "SELECT COUNT(*) FROM tickets WHERE showtime_id = :showtimeId"
                ).setParameter("showtimeId", id).getSingleResult();

                System.out.println("Ticket count for showtime ID " + id + ": " + ticketCount);

                if (ticketCount > 0) {
                    System.out.println("Warning: Showtime ID " + id + " has " + ticketCount + " tickets. Using soft delete.");
                    // Soft delete: set is_active = false bằng native query
                    int updated = entityManager.createNativeQuery(
                            "UPDATE showtimes SET is_active = false WHERE id = :id"
                    ).setParameter("id", id).executeUpdate();
                    entityManager.flush();
                    entityManager.clear();
                    System.out.println("Showtime ID " + id + " soft deleted (set is_active = false). Rows updated: " + updated);
                } else {
                    // Hard delete: xóa thật trong database bằng native query
                    System.out.println("Attempting hard delete using native query...");
                    try {
                        // Xóa bằng native query (xóa trực tiếp trong DB, bỏ qua JPA)
                        showtimeRepository.deleteShowtimeById(id);
                        entityManager.flush();
                        entityManager.clear();
                        System.out.println("Showtime ID " + id + " deleted using native query");
                    } catch (Exception e) {
                        System.err.println("Error with native query delete: " + e.getMessage());
                        e.printStackTrace();
                        // Fallback: soft delete nếu hard delete fail (có thể do foreign key)
                        System.out.println("Falling back to soft delete...");
                        int updated = entityManager.createNativeQuery(
                                "UPDATE showtimes SET is_active = false WHERE id = :id"
                        ).setParameter("id", id).executeUpdate();
                        entityManager.flush();
                        entityManager.clear();
                        System.out.println("Showtime ID " + id + " soft deleted as fallback. Rows updated: " + updated);
                    }
                }

                // Verify deletion sau khi flush và clear
                entityManager.clear(); // Clear cache để query lại từ database
                Optional<Showtime> verifyOpt = showtimeRepository.findById(id);
                if (verifyOpt.isPresent()) {
                    Showtime verify = verifyOpt.get();
                    System.out.println("WARNING: Verification: Showtime still exists! is_active = " + verify.getActive());
                    // Force soft delete nếu vẫn còn
                    int updated = entityManager.createNativeQuery(
                            "UPDATE showtimes SET is_active = false WHERE id = :id"
                    ).setParameter("id", id).executeUpdate();
                    entityManager.flush();
                    entityManager.clear();
                    System.out.println("Force soft delete applied. Rows updated: " + updated);
                } else {
                    System.out.println("Verification: Showtime successfully deleted from database");
                }

                redirectAttributes.addFlashAttribute("success", "Xóa giờ chiếu thành công!");

            } else {
                System.err.println("Showtime ID " + id + " not found in database");
                redirectAttributes.addFlashAttribute("error", "Không tìm thấy giờ chiếu để xóa!");
            }
        } catch (Exception e) {
            System.err.println("Error deleting showtime ID " + id + ": " + e.getMessage());
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "Có lỗi xảy ra khi xóa giờ chiếu: " + e.getMessage());
        }

        // Redirect về trang edit của phim nếu có movieId, nếu không thì về danh sách
        if (redirectMovieId != null) {
            System.out.println("Redirecting to: /admin/movies/" + redirectMovieId + "/edit");
            return "redirect:/admin/movies/" + redirectMovieId + "/edit";
        }
        System.out.println("Redirecting to: /admin/movies");
        return "redirect:/admin/movies";
    }
}