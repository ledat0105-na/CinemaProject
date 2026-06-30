package hunglcb.example.module5.service;

import hunglcb.example.module5.entity.PromotionCampaign;
import hunglcb.example.module5.entity.PromotionCode;
import hunglcb.example.module5.entity.User;
import hunglcb.example.module5.enums.PromotionCodeStatus;
import hunglcb.example.module5.repository.PromotionCampaignRepository;
import hunglcb.example.module5.repository.PromotionCodeRepository;
import hunglcb.example.module5.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class PromotionClaimService {
    
    @Autowired
    private PromotionCampaignRepository promotionCampaignRepository;
    
    @Autowired
    private PromotionCodeRepository promotionCodeRepository;
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private PromotionCodeGeneratorService codeGeneratorService;

    @Transactional
    public String claimPromotionCode(Integer campaignId, Integer userId) throws Exception {
        Optional<PromotionCampaign> campaignOpt = promotionCampaignRepository.findById(campaignId);
        if (campaignOpt.isEmpty()) {
            throw new Exception("Khuyến mãi không tồn tại");
        }
        
        PromotionCampaign campaign = campaignOpt.get();
        
        LocalDateTime now = LocalDateTime.now();
        Boolean active = campaign.getActive();
        if (active == null || !active || now.isBefore(campaign.getStartDate()) || now.isAfter(campaign.getEndDate())) {
            throw new Exception("Khuyến mãi không còn hiệu lực");
        }
        
        // Kiểm tra trong promotion_code xem user đã nhận hoặc sử dụng mã của campaign này chưa
        List<PromotionCode> existingCodes = promotionCodeRepository.findClaimedOrUsedCodesByCampaignIdAndUserId(campaignId, userId);
        if (!existingCodes.isEmpty()) {
            PromotionCode existingCode = existingCodes.get(0);
            if (existingCode.getStatus() == PromotionCodeStatus.USED) {
                throw new Exception("Bạn đã sử dụng mã khuyến mãi này để thanh toán rồi. Không thể nhận lại mã này.");
            } else {
                throw new Exception("Bạn đã nhận mã khuyến mãi này rồi. Vui lòng kiểm tra trong \"Mã của tôi\". Mã của bạn: " + existingCode.getCodeValue());
            }
        }

        Integer amount = campaign.getAmount();
        if (amount == null || amount <= 0) {
            throw new Exception("Campaign không có số lượng mã hợp lệ (Amount: " + amount + ")");
        }
        
        Long claimedCount = promotionCodeRepository.countClaimedCodesByCampaignId(campaignId);
        if (claimedCount == null) {
            claimedCount = 0L;
        }

        long availableCount = (long) amount - claimedCount;
        
        if (availableCount <= 0) {
            throw new Exception("Đã hết mã khuyến mãi (Amount: " + amount + ", Đã claim: " + claimedCount + ", Còn lại: " + availableCount + ")");
        }
        
        Optional<User> userOpt = userRepository.findById(userId);
        if (userOpt.isEmpty()) {
            throw new Exception("Người dùng không tồn tại");
        }
        User user = userOpt.get();

        String prefix = campaign.getCodePrefix();
        if (prefix == null || prefix.trim().isEmpty()) {
            prefix = "CODE-";
        } else {
            prefix = prefix.trim();
        }

        String codeValue;
        int attempts = 0;
        int maxAttempts = 100;
        
        do {
            String randomPart = generateRandomString(6);
            codeValue = prefix + randomPart;
            attempts++;
            
            if (attempts > maxAttempts) {
                throw new Exception("Không thể tạo mã code duy nhất sau " + maxAttempts + " lần thử");
            }
        } while (promotionCodeRepository.findByCodeValue(codeValue).isPresent());

        PromotionCode newCode = PromotionCode.builder()
                .campaign(campaign)
                .codeValue(codeValue)
                .status(PromotionCodeStatus.CLAIMED)
                .usedByUser(user)
                .usedAt(LocalDateTime.now())
                .build();
        
        promotionCodeRepository.save(newCode);
        
        return codeValue;
    }
    
    private String generateRandomString(int length) {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        StringBuilder result = new StringBuilder();
        java.util.Random random = new java.security.SecureRandom();
        
        for (int i = 0; i < length; i++) {
            result.append(chars.charAt(random.nextInt(chars.length())));
        }
        
        return result.toString();
    }
    
    @Transactional
    public void generatePromotionCodes(Integer campaignId, int quantity, 
                                       String prefix, String suffix, int middleLength,
                                       boolean useLetters, boolean useNumbers) throws Exception {
        Optional<PromotionCampaign> campaignOpt = promotionCampaignRepository.findById(campaignId);
        if (campaignOpt.isEmpty()) {
            throw new Exception("Campaign không tồn tại");
        }
        
        PromotionCampaign campaign = campaignOpt.get();
        
        for (int i = 0; i < quantity; i++) {
            String codeValue;
            boolean isUnique = false;
            int attempts = 0;
            int maxAttempts = 100;
            
            while (!isUnique && attempts < maxAttempts) {
                codeValue = codeGeneratorService.generateCode(prefix, suffix, middleLength, useLetters, useNumbers);
                
                Optional<PromotionCode> existingCode = promotionCodeRepository.findByCodeValue(codeValue);
                if (existingCode.isEmpty()) {
                    isUnique = true;
                    
                    PromotionCode promotionCode = PromotionCode.builder()
                            .campaign(campaign)
                            .codeValue(codeValue)
                            .status(PromotionCodeStatus.AVAILABLE)
                            .build();
                    
                    promotionCodeRepository.save(promotionCode);
                }
                attempts++;
            }
            
            if (!isUnique) {
                throw new Exception("Không thể tạo mã code unique sau " + maxAttempts + " lần thử");
            }
        }
        
        campaign.setTotalQuantity(campaign.getTotalQuantity() + quantity);
        promotionCampaignRepository.save(campaign);
    }
}

